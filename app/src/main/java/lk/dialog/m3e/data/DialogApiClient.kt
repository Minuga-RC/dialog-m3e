package lk.dialog.m3e.data

import android.os.Build
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import lk.dialog.m3e.BuildConfig
import okhttp3.FormBody
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.security.KeyFactory
import java.security.spec.X509EncodedKeySpec
import java.util.Locale
import java.util.UUID
import java.util.concurrent.CopyOnWriteArrayList
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class DialogApiClient(
    private val sessionStore: SessionStore? = null,
    private val onSessionRefreshed: ((DialogSession) -> Unit)? = null
) {

    companion object {
        private const val BASE_URL = "https://selfcare.dialog.lk/scapp_6_0_1/index.php?r="
        private const val REFRESH_ROUTE = "/scapp/authProxy/actualizar"
        private const val VALIDATE_AUTH_ROUTE = "/scapp/authProxy/validateAuth"
        private const val DEVICE_CONFIG_ROUTE = "/scapp/devices/getConfig"
        private const val REGISTER_DEVICE_ROUTE = "/scapp/cid/registerDevice"
        private const val DID_AUTHORIZE_BASE = "https://did.dialog.lk/authproxy/oauth2/authorize/operator/spark"
        private val SSO_DECRYPT_KEY: String get() = BuildConfig.DIALOG_SSO_DECRYPT_KEY
        private val SSO_DECRYPT_IV: String get() = BuildConfig.DIALOG_SSO_DECRYPT_IV
        private val APP_KEY: String get() = BuildConfig.DIALOG_APP_KEY
        private val CERT_PREFIX: String get() = BuildConfig.DIALOG_CERT_PREFIX
        private val CERT_SUFFIX: String get() = BuildConfig.DIALOG_CERT_SUFFIX
        private const val APP_VERSION = "18.7.0"
        private const val APP_BUILD = "1130100232"
        private const val ALNUM = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
        private val refreshMutex = Mutex()
        private val PAY_RSA_PUBLIC_KEY_B64: String get() = BuildConfig.DIALOG_PAY_RSA_PUBLIC_KEY_B64
    }

    private val random = DialogNetwork.secureRandom

    val json: Json = DialogNetwork.json

    val okHttpClient: OkHttpClient = DialogNetwork.httpClient

    private val paymentHttpClient: OkHttpClient = DialogNetwork.paymentHttpClient

    private val recentMetrics = CopyOnWriteArrayList<ApiTimingMetric>()

    fun getRecentMetrics(): List<ApiTimingMetric> = recentMetrics.toList()

    private fun randAlnum(len: Int): String = buildString(len) {
        repeat(len) { append(ALNUM[random.nextInt(ALNUM.length)]) }
    }

    private fun randDigits(len: Int): String = buildString(len) {
        repeat(len) { append(('0'.code + random.nextInt(10)).toChar()) }
    }

    /**
     * Encrypts the numeric payment amount using Dialog's 4096-bit RSA public key
     * with PKCS1 padding, returning lowercase hex + "_1" (matching MyDialog's getTmpPayAmount).
     */
    fun encryptPaymentAmount(amountPlain: String): String {
        return try {
            val keyBytes = Base64.decode(PAY_RSA_PUBLIC_KEY_B64, Base64.DEFAULT)
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(X509EncodedKeySpec(keyBytes))
            val cipher = Cipher.getInstance("RSA/ECB/PKCS1Padding")
            cipher.init(Cipher.ENCRYPT_MODE, publicKey)
            val encrypted = cipher.doFinal(amountPlain.toByteArray(Charsets.UTF_8))
            val hex = buildString(encrypted.size * 2) {
                for (b in encrypted) {
                    val v = b.toInt() and 0xFF
                    append(Character.forDigit(v ushr 4, 16))
                    append(Character.forDigit(v and 0x0F, 16))
                }
            }
            "${hex}_1"
        } catch (_: Throwable) {
            "${amountPlain}__0"
        }
    }

    private fun formatCleanAmount(amount: Double): String {
        return if (amount % 1.0 == 0.0) {
            amount.toLong().toString()
        } else {
            String.format(Locale.US, "%.2f", amount).trimEnd('0').trimEnd('.')
        }
    }

    private fun generateRequestSignature(): Pair<String, String> {
        val rawReqId = randAlnum(15)
        val requestId = Base64.encodeToString(rawReqId.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val part0 = CERT_PREFIX + randAlnum(5) + CERT_SUFFIX
        val timestampSec = (System.currentTimeMillis() / 1000L).toString()
        val part1Raw = rawReqId.substring(0, 8).reversed() + timestampSec
        val part1 = Base64.encodeToString(part1Raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        val part2Raw = (randAlnum(3) + APP_KEY.take(5) + randAlnum(5) + APP_KEY).reversed()
        val part2 = Base64.encodeToString(part2Raw.toByteArray(Charsets.UTF_8), Base64.NO_WRAP)

        return requestId to "${part0}_${part1}_${part2}"
    }

    private data class RawHttpOutcome(
        val statusCode: Int,
        val body: String?,
        val error: Throwable? = null
    )

    private suspend inline fun <reified T> post(
        route: String,
        session: DialogSession,
        activeConnection: ManagedConnection? = null,
        extraParams: Map<String, String> = emptyMap(),
        routeName: String = "home",
        includeNoErrorMsg: Boolean = true,
        useLongTimeout: Boolean = false
    ): Result<T> = postRaw(
        route = route,
        session = session,
        activeConnection = activeConnection,
        extraParams = extraParams,
        routeName = routeName,
        includeNoErrorMsg = includeNoErrorMsg,
        useLongTimeout = useLongTimeout
    ).mapCatching { bodyStr ->
        json.decodeFromString<T>(bodyStr)
    }

    private suspend fun postRaw(
        route: String,
        session: DialogSession,
        activeConnection: ManagedConnection? = null,
        extraParams: Map<String, String> = emptyMap(),
        routeName: String = "home",
        includeNoErrorMsg: Boolean = true,
        useLongTimeout: Boolean = false
    ): Result<String> = withContext(Dispatchers.IO) {
        val isPublicAuthRoute = route.equals(REFRESH_ROUTE, ignoreCase = true) ||
            route.equals(VALIDATE_AUTH_ROUTE, ignoreCase = true) ||
            route.equals(DEVICE_CONFIG_ROUTE, ignoreCase = true)
        var effectiveSession = if (!isPublicAuthRoute) {
            sessionStore?.loadSession()?.takeIf { it.isConfigured } ?: session
        } else {
            session
        }

        // Proactive renewal when JWT is missing, expired, or within 48h of expiry
        if (!isPublicAuthRoute && effectiveSession.hasRefreshCredentials) {
            val meta = SessionParser.decodeJwt(effectiveSession.jwt)
            if (effectiveSession.jwt.isBlank() || meta == null || meta.needsProactiveRefresh) {
                ensureRefreshedSession(effectiveSession, force = false).getOrNull()?.let {
                    effectiveSession = it
                }
            }
        }

        var outcome = executeSinglePost(
            route = route,
            session = effectiveSession,
            activeConnection = activeConnection,
            extraParams = extraParams,
            routeName = routeName,
            includeNoErrorMsg = includeNoErrorMsg,
            useLongTimeout = useLongTimeout
        )

        // Reactive renewal matching official MyDialog (HTTP 401 or invalid_access_token)
        val shouldRetryWithRefresh = !isPublicAuthRoute &&
            effectiveSession.hasRefreshCredentials &&
            (outcome.statusCode == 401 || isAuthExpiredBody(outcome.body))

        if (shouldRetryWithRefresh) {
            val refreshed = ensureRefreshedSession(
                candidate = effectiveSession,
                force = true,
                failedJwt = effectiveSession.jwt
            ).getOrNull()

            if (refreshed != null && refreshed.jwt.isNotBlank()) {
                outcome = executeSinglePost(
                    route = route,
                    session = refreshed,
                    activeConnection = activeConnection,
                    extraParams = extraParams,
                    routeName = routeName,
                    includeNoErrorMsg = includeNoErrorMsg,
                    useLongTimeout = useLongTimeout
                )
            }
        }

        val err = outcome.error
        val body = outcome.body
        if (err != null) {
            Result.failure(err)
        } else if (outcome.statusCode !in 200..299 || body == null) {
            Result.failure(IllegalStateException("HTTP ${outcome.statusCode} from $route"))
        } else {
            Result.success(body)
        }
    }

    private fun executeSinglePost(
        route: String,
        session: DialogSession,
        activeConnection: ManagedConnection?,
        extraParams: Map<String, String>,
        routeName: String,
        includeNoErrorMsg: Boolean,
        useLongTimeout: Boolean
    ): RawHttpOutcome {
        val startMs = System.currentTimeMillis()
        var statusCode = -1
        return try {
            val (requestId, signature) = generateRequestSignature()
            val uniqId = randDigits(12)

            val conn = activeConnection?.connRef?.ifBlank { session.conn } ?: session.conn
            val lob = activeConnection?.lob?.ifBlank { session.lob } ?: session.lob
            val connType = activeConnection?.connType?.ifBlank { session.connType } ?: session.connType
            val nic = activeConnection?.nic?.ifBlank { session.nic } ?: session.nic
            val isHybrid = activeConnection?.effectiveHybrid ?: session.isHybrid
            val appId = session.effectiveAppId

            val form = FormBody.Builder()
            for ((k, v) in extraParams) {
                form.add(k, v)
            }
            if (includeNoErrorMsg) {
                form.add("noErrorMsg", "true")
            }
            form.add("imsi", session.imsi)
                .add("appLanguage", "en")
                .add("nic", nic)
                .add("deviceManufacturer", Build.MANUFACTURER ?: "Google")
                .add("deviceBrand", Build.BRAND ?: "google")
                .add("deviceModel", Build.MODEL ?: "Android")
                .add("deviceModelId", Build.DEVICE ?: "generic")
                .add("deviceOs", "Android")
                .add("device_os", "android")
                .add("deviceOsVersion", Build.VERSION.RELEASE ?: "16")
                .add("deviceCarrier", "Dialog")
                .add("appVersion", APP_VERSION)
                .add("appBuildNo", APP_BUILD)
                .add("ver_code", APP_BUILD)
                .add("ver_name", APP_VERSION)
                .add("network_type", "null")
                .add("appReadableVersion", "$APP_VERSION.$APP_BUILD")
                .add("imei", "null")
                .add("device_type", "mobile")
                .add("uniq_id", uniqId)
                .add("route", routeName)
                .add("customerId", "")
                .add("appId", appId)
                .add("token", session.jwt)
                .add("lob", lob)
                .add("conn", conn)
                .add("dev", "0")
                .add("codeVersion", "undefined")
                .add("isCidLogin", "true")
                .add("walletId", session.walletId)
                .add("connType", connType)
                .add("isHybrid", isHybrid.toString())
                .add("traceId", "MDA$uniqId")
                .add("requestId", requestId)
                .add("appSignature", signature)

            val request = Request.Builder()
                .url(BASE_URL + route)
                .header("accept", "application/json")
                .post(form.build())
                .build()

            val client = if (useLongTimeout) paymentHttpClient else okHttpClient
            client.newCall(request).execute().use { response ->
                statusCode = response.code
                val bodyStr = response.body.string()
                val duration = System.currentTimeMillis() - startMs
                recordMetric(route, statusCode, duration, response.isSuccessful)
                RawHttpOutcome(statusCode = statusCode, body = bodyStr)
            }
        } catch (t: Throwable) {
            val duration = System.currentTimeMillis() - startMs
            recordMetric(route, statusCode, duration, false)
            RawHttpOutcome(statusCode = statusCode, body = null, error = t)
        }
    }

    private fun isAuthExpiredBody(body: String?): Boolean {
        if (body.isNullOrBlank()) return false
        val failed = body.contains("\"success\":false", ignoreCase = true) ||
            body.contains("\"success\": false", ignoreCase = true)
        if (!failed) return false
        return body.contains("invalid_access_token", ignoreCase = true) ||
            body.contains("token_expired", ignoreCase = true)
    }

    private suspend fun ensureRefreshedSession(
        candidate: DialogSession,
        force: Boolean,
        failedJwt: String? = null
    ): Result<DialogSession> = refreshMutex.withLock {
        val latest = sessionStore?.loadSession()?.takeIf { it.hasRefreshCredentials } ?: candidate
        if (!latest.hasRefreshCredentials) {
            return@withLock Result.failure(IllegalStateException("Refresh Token and App ID are required to renew session."))
        }
        if (force && failedJwt != null && latest.jwt.isNotBlank() && latest.jwt != failedJwt) {
            // Another concurrent request already renewed the JWT while waiting for the lock
            return@withLock Result.success(latest)
        }
        if (!force && latest.jwt.isNotBlank()) {
            val meta = SessionParser.decodeJwt(latest.jwt)
            if (meta != null && !meta.needsProactiveRefresh) {
                return@withLock Result.success(latest)
            }
        }
        performRefreshUnlocked(latest)
    }

    /**
     * Exchanges (refreshToken, appId) via MyDialog's /scapp/authProxy/actualizar endpoint
     * to mint a fresh 1,000-hour (~41.7-day) JWT, capture rotated refreshToken, and auto-fill
     * Primary connection, NIC, and Wallet ID when missing.
     */
    suspend fun refreshAccessToken(session: DialogSession): Result<DialogSession> = refreshMutex.withLock {
        performRefreshUnlocked(session)
    }

    private suspend fun performRefreshUnlocked(session: DialogSession): Result<DialogSession> = withContext(Dispatchers.IO) {
        val rt = session.refreshToken.trim()
        val appId = session.effectiveAppId.trim()
        if (rt.isBlank() || appId.isBlank()) {
            return@withContext Result.failure(
                IllegalArgumentException("Both Refresh Token and App ID UUID are required to fetch a JWT.")
            )
        }

        // Dialog's authProxy/actualizar validates (refreshToken, appId) and does not require a valid JWT
        val refreshDraft = session.copy(jwt = "", appId = appId)
        val outcome = executeSinglePost(
            route = REFRESH_ROUTE,
            session = refreshDraft,
            activeConnection = null,
            extraParams = mapOf("refreshToken" to rt),
            routeName = "home",
            includeNoErrorMsg = false,
            useLongTimeout = false
        )

        if (outcome.error != null) {
            return@withContext Result.failure(outcome.error)
        }
        val bodyStr = outcome.body.orEmpty()
        val parsed = runCatching { json.decodeFromString<RefreshTokenResponse>(bodyStr) }.getOrNull()
        val data = parsed?.data
        if (outcome.statusCode !in 200..299 || parsed == null || !parsed.success || data == null || data.token.isBlank()) {
            val reason = listOfNotNull(parsed?.info, parsed?.message, parsed?.error)
                .firstOrNull { it.isNotBlank() }
                ?: "HTTP ${outcome.statusCode} from token refresh"
            return@withContext Result.failure(IllegalStateException("Token refresh failed: $reason"))
        }

        val updated = mergeAuthDataIntoSession(
            base = session,
            data = data,
            fallbackRefreshToken = rt,
            fallbackAppId = appId
        )

        sessionStore?.saveSession(updated)
        onSessionRefreshed?.invoke(updated)
        Result.success(updated)
    }

    private fun mergeAuthDataIntoSession(
        base: DialogSession,
        data: AuthRefreshData,
        fallbackRefreshToken: String = "",
        fallbackAppId: String = ""
    ): DialogSession {
        val primary = data.connectionList.firstOrNull { it.isPrimary } ?: data.connectionList.firstOrNull()
        val resolvedConn = base.conn.ifBlank { primary?.number?.let(::normalizeApiConn).orEmpty() }
        val primaryLob = primary?.lob?.trim().orEmpty()
        val resolvedLob = if (base.conn.isBlank() && primaryLob.isNotBlank()) {
            val rawLob = primaryLob.uppercase(Locale.US)
            if (rawLob == "HBB") "LTE" else rawLob
        } else {
            base.lob.ifBlank { "MOBILE" }
        }
        val primaryConnType = primary?.connectionType?.trim().orEmpty()
        val resolvedConnType = if (base.conn.isBlank() && primaryConnType.isNotBlank()) {
            primaryConnType.uppercase(Locale.US)
        } else {
            base.connType.ifBlank { "PREPAID" }
        }
        val resolvedHybrid = if (base.conn.isBlank() && primary != null) primary.isHybrid else base.isHybrid
        val resolvedNic = base.nic.ifBlank { primary?.identificationNumber.orEmpty() }

        return base.copy(
            jwt = data.token.trim(),
            refreshToken = data.refreshToken.trim().ifBlank { fallbackRefreshToken },
            lastTokenRefreshMs = System.currentTimeMillis(),
            conn = resolvedConn,
            appId = data.uuid.trim().ifBlank { fallbackAppId },
            nic = resolvedNic,
            walletId = data.walletId.trim().ifBlank { base.walletId },
            lob = resolvedLob,
            connType = resolvedConnType,
            isHybrid = resolvedHybrid
        )
    }

    // ==================== Standalone Dialog ID (DID) OAuth2 Login ====================

    private fun randHex(byteLen: Int): String {
        val bytes = ByteArray(byteLen)
        random.nextBytes(bytes)
        return buildString(byteLen * 2) {
            for (b in bytes) {
                val v = b.toInt() and 0xFF
                append(Character.forDigit(v ushr 4, 16))
                append(Character.forDigit(v and 0x0F, 16))
            }
        }
    }

    private fun decryptSsoClientId(encryptedB64: String): String {
        val keyBytes = ByteArray(32)
        val rawKey = SSO_DECRYPT_KEY.toByteArray(Charsets.UTF_8)
        System.arraycopy(rawKey, 0, keyBytes, 0, minOf(rawKey.size, 32))
        val ivBytes = SSO_DECRYPT_IV.toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        val plain = cipher.doFinal(Base64.decode(encryptedB64.trim(), Base64.DEFAULT))
        return String(plain, Charsets.UTF_8).trim()
    }

    /**
     * Fetches the live production OAuth2 client ID and redirect URI from Dialog's
     * /scapp/devices/getConfig endpoint and constructs the Dialog ID (Mobile Connect) login URL.
     */
    suspend fun prepareDidLogin(): Result<DidLoginConfig> = withContext(Dispatchers.IO) {
        try {
            val outcome = executeSinglePost(
                route = DEVICE_CONFIG_ROUTE,
                session = DialogSession(),
                activeConnection = null,
                extraParams = mapOf("isDid" to "PROD"),
                routeName = "home",
                includeNoErrorMsg = false,
                useLongTimeout = false
            )
            if (outcome.error != null) return@withContext Result.failure(outcome.error)
            val bodyStr = outcome.body.orEmpty()
            val cfg = runCatching { json.decodeFromString<DeviceConfigResponse>(bodyStr) }.getOrNull()
            if (outcome.statusCode !in 200..299 || cfg == null || !cfg.success ||
                cfg.encryptedClientId.isBlank() || cfg.url.isBlank()
            ) {
                val msg = cfg?.info ?: cfg?.message ?: "HTTP ${outcome.statusCode} loading Dialog login config"
                return@withContext Result.failure(IllegalStateException(msg))
            }

            val clientId = decryptSsoClientId(cfg.encryptedClientId)
            val redirectUrl = cfg.url.trim()
            val nonce = randHex(32)
            val state = randAlnum(22)

            fun enc(v: String) = URLEncoder.encode(v, "UTF-8")
            val query = listOf(
                "redirect_uri" to redirectUrl,
                "client_id" to clientId,
                "response_type" to "code",
                "scope" to "openid",
                "nonce" to nonce,
                "state" to state,
                "acr_values" to "2",
                "mode" to "login"
            ).joinToString("&") { (k, v) -> "${enc(k)}=${enc(v)}" }

            Result.success(
                DidLoginConfig(
                    authorizeUrl = "$DID_AUTHORIZE_BASE?$query",
                    redirectUrl = redirectUrl,
                    nonce = nonce,
                    state = state,
                    clientId = clientId
                )
            )
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    /**
     * Exchanges the OAuth2 authorization code returned by Dialog ID via /scapp/authProxy/validateAuth
     * for a full 41.7-day JWT + auto-renewing refreshToken + Primary connection + Wallet ID,
     * then performs best-effort /scapp/cid/registerDevice so Notifications work out of the box.
     */
    suspend fun completeDidLogin(
        authCode: String,
        nonce: String,
        existingSession: DialogSession = DialogSession()
    ): Result<DialogSession> = withContext(Dispatchers.IO) {
        try {
            val cleanCode = authCode.trim()
            if (cleanCode.isBlank()) {
                return@withContext Result.failure(IllegalArgumentException("Missing authorization code from Dialog ID."))
            }

            val deviceFingerprint = existingSession.imsi.ifBlank {
                "${randHex(8)}_${UUID.randomUUID()}"
            }

            val outcome = executeSinglePost(
                route = VALIDATE_AUTH_ROUTE,
                session = DialogSession(imsi = deviceFingerprint),
                activeConnection = null,
                extraParams = linkedMapOf(
                    "authCode" to cleanCode,
                    "nonce" to nonce
                ),
                routeName = "home",
                includeNoErrorMsg = false,
                useLongTimeout = false
            )
            if (outcome.error != null) return@withContext Result.failure(outcome.error)

            val bodyStr = outcome.body.orEmpty()
            val parsed = runCatching { json.decodeFromString<RefreshTokenResponse>(bodyStr) }.getOrNull()
            val data = parsed?.data
            if (outcome.statusCode !in 200..299 || parsed == null || !parsed.success || data == null || data.token.isBlank()) {
                val reason = listOfNotNull(parsed?.info, parsed?.message, parsed?.error)
                    .firstOrNull { it.isNotBlank() }
                    ?: "HTTP ${outcome.statusCode} validating Dialog login"
                return@withContext Result.failure(IllegalStateException("Sign-in failed: $reason"))
            }

            var signedIn = mergeAuthDataIntoSession(
                base = DialogSession(
                    imsi = deviceFingerprint,
                    deviceId = existingSession.deviceId
                ),
                data = data,
                fallbackRefreshToken = data.refreshToken,
                fallbackAppId = data.uuid
            )

            // Best-effort device registration to obtain device_id for Notifications & Inbox sync
            if (signedIn.deviceId.isBlank() && signedIn.conn.isNotBlank()) {
                val regExtras = buildMap {
                    if (data.subs.isNotBlank()) put("subs_id", data.subs)
                    put("conn", signedIn.conn)
                }
                val regOutcome = executeSinglePost(
                    route = REGISTER_DEVICE_ROUTE,
                    session = signedIn,
                    activeConnection = null,
                    extraParams = regExtras,
                    routeName = "home",
                    includeNoErrorMsg = true,
                    useLongTimeout = false
                )
                val regResp = regOutcome.body?.let {
                    runCatching { json.decodeFromString<RegisterDeviceResponse>(it) }.getOrNull()
                }
                val regDeviceId = regResp?.data?.deviceIdText.orEmpty()
                if (regDeviceId.isNotBlank()) {
                    signedIn = signedIn.copy(deviceId = regDeviceId)
                }
            }

            sessionStore?.saveSession(signedIn)
            onSessionRefreshed?.invoke(signedIn)
            Result.success(signedIn)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    private fun recordMetric(route: String, code: Int, durationMs: Long, ok: Boolean) {
        recentMetrics.add(0, ApiTimingMetric(route.substringAfterLast('/'), code, durationMs, ok))
        while (recentMetrics.size > 25) {
            recentMetrics.removeAt(recentMetrics.lastIndex)
        }
    }

    suspend fun getManageList(session: DialogSession): Result<ManageConnectionsResponse> {
        val extras = buildMap {
            put("lang", "en")
            put("withStatus", "no")
            if (session.deviceId.isNotBlank()) put("id", session.deviceId)
        }
        return post("/scapp/accountsInfo/GetManageList", session, null, extras)
    }

    suspend fun getConnDetails(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<ConnDetailsResponse> = post(
        "/scapp/midendProxy/getConnDetails",
        session,
        connection,
        mapOf("overrideCurrAcc" to "true")
    )

    suspend fun getUsageInfo(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<UsageInfoResponse> {
        val serviceType = connection?.serviceType ?: session.serviceType
        return post(
            "/scapp/midendProxy/getUsageInfo",
            session,
            connection,
            mapOf("serviceType" to serviceType)
        )
    }

    suspend fun getDataUsageInfo(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<DataUsageDetailResponse> = post(
        "/scapp/midendProxy/getDataUsageInfo",
        session,
        connection
    )

    suspend fun getBill(
        session: DialogSession,
        connection: ManagedConnection?,
        subCat: String = "REGULAR",
        brcode: String = "BR01"
    ): Result<BillResponse> = post(
        "/scapp/midendProxy/getBill",
        session,
        connection,
        mapOf(
            "componentType" to "bill",
            "hybridStatus" to (connection?.effectiveHybrid ?: session.isHybrid).toString(),
            "subCat" to subCat,
            "brcode" to brcode
        )
    )

    suspend fun getOffers(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<NboOffersResponse> {
        val conn = connection?.connRef?.ifBlank { session.conn } ?: session.conn
        val lob = connection?.lob?.ifBlank { session.lob } ?: session.lob
        val connType = connection?.connType?.ifBlank { session.connType } ?: session.connType
        return post(
            "/webapp/OfferUtilization/getNboOffer",
            session,
            connection,
            mapOf(
                "offerConn" to conn,
                "offerLob" to lob,
                "offerConnType" to connType
            )
        )
    }

    suspend fun getDashboardBanners(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<DashboardBannersResponse> = post(
        "/scapp/midendProxy/getDashboardBanners",
        session,
        connection
    )

    suspend fun getOtherServices(
        session: DialogSession,
        connection: ManagedConnection?,
        mainType: String = "allPackage"
    ): Result<OtherServicesResponse> {
        val serviceType = connection?.serviceType ?: session.serviceType
        return post(
            "/scapp/midendProxy/getOtherServices",
            session,
            connection,
            mapOf(
                "serviceType" to serviceType,
                "mainType" to mainType
            )
        )
    }

    suspend fun getUnreadCount(
        session: DialogSession
    ): Result<UnreadCountResponse> {
        val extras = if (session.deviceId.isNotBlank()) mapOf("device_id" to session.deviceId) else emptyMap()
        return post("/scapp/cmTemplates/GetUnreadMessagesByAllConns", session, null, extras)
    }

    suspend fun getNotifications(
        session: DialogSession,
        allConnections: List<ManagedConnection>
    ): Result<NotificationsResponse> {
        val cons = allConnections.mapNotNull { it.connRef.takeIf(String::isNotBlank) }
            .ifEmpty { listOf(session.conn) }
            .distinct()
            .joinToString(",")
        val extras = buildMap {
            put("cons", cons)
            if (session.deviceId.isNotBlank()) put("device_id", session.deviceId)
        }
        return post("/scapp/cmTemplates/getMsgInfoByAllConn", session, null, extras, routeName = "notifications")
    }

    suspend fun markNotificationsRead(
        session: DialogSession,
        ids: List<String>
    ): Result<NotificationActionResponse> {
        val cleanIds = ids.map { it.trim() }.filter(String::isNotBlank).distinct()
        if (cleanIds.isEmpty()) return Result.success(NotificationActionResponse(success = true))
        val extras = buildMap {
            put("ids", cleanIds.joinToString(","))
            if (session.deviceId.isNotBlank()) put("device_id", session.deviceId)
        }
        return post(
            "/scapp/cmTemplates/changeReadStatus",
            session,
            null,
            extras,
            routeName = "notifications",
            includeNoErrorMsg = false
        )
    }

    suspend fun deleteNotifications(
        session: DialogSession,
        ids: List<String>
    ): Result<NotificationActionResponse> {
        val cleanIds = ids.map { it.trim() }.filter(String::isNotBlank).distinct()
        if (cleanIds.isEmpty()) return Result.success(NotificationActionResponse(success = true))
        val extras = buildMap {
            put("ids", cleanIds.joinToString(","))
            if (session.deviceId.isNotBlank()) put("device_id", session.deviceId)
        }
        return post(
            "/scapp/cmTemplates/deleteMsg",
            session,
            null,
            extras,
            routeName = "notifications",
            includeNoErrorMsg = false
        )
    }

    suspend fun getFiveGStatus(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<FiveGStatusResponse> = post(
        "/scapp/FiveG/getStatus",
        session,
        connection
    )

    /**
     * Toggles Dialog's SD/HD Video Quality setting (backed by /scapp/FiveG/actDeact).
     * `enableSdMode = true` sends `action=ACT` (SD 360p ON);
     * `enableSdMode = false` sends `action=DEACT` (HD ON).
     */
    suspend fun setFiveGStatus(
        session: DialogSession,
        connection: ManagedConnection?,
        enableSdMode: Boolean
    ): Result<FiveGActionResponse> = post(
        route = "/scapp/FiveG/actDeact",
        session = session,
        activeConnection = connection,
        extraParams = mapOf("action" to if (enableSdMode) "ACT" else "DEACT"),
        routeName = "home",
        includeNoErrorMsg = false
    )

    suspend fun getDataPackages(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<TabbedPackagesResponse> {
        val extras = buildMap {
            put("tabIds", "all")
            if (connection?.effectiveHybrid == true) put("isHybrid", "true")
        }
        return post("/webapp/dataPackages/getPackages", session, connection, extras)
    }

    suspend fun getComboPackages(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<FlatPackagesResponse> = post(
        "/webapp/comboPackages/GetPackages",
        session,
        connection
    )

    suspend fun getVoicePackages(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<FlatPackagesResponse> = post(
        "/webapp/voicePackages/GetPackages",
        session,
        connection
    )

    suspend fun getPowerPlanPackages(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<TabbedPackagesResponse> = post(
        "/webapp/PowerPlan/getPackages",
        session,
        connection
    )

    suspend fun getRecommendedPackages(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<QuickAddonResponse> {
        val serviceType = connection?.serviceType ?: session.serviceType
        val isPostpaid = connection?.connType.equals("POSTPAID", ignoreCase = true)
        return post(
            "/scapp/midendProxy/getQuickAddonAndReload",
            session,
            connection,
            mapOf(
                "powerPlanUser" to "false",
                "productType" to if (isPostpaid) "quick_addon" else "recommended_pack",
                "limit" to "10",
                "page" to "1",
                "serviceType" to serviceType,
                "idType" to "NIC"
            )
        )
    }

    suspend fun getUsageBarChart(
        session: DialogSession,
        connection: ManagedConnection?,
        usageType: String = "data",
        rangeType: String = "daily",
        dataType: String = "all"
    ): Result<UsageBarChartResponse> = post(
        "/webapp/UsageHistory/BarChart",
        session,
        connection,
        mapOf(
            "usageType" to usageType,
            "rangeType" to rangeType,
            "startDate" to "",
            "endDate" to "",
            "dataType" to dataType,
            "initialCall" to "true"
        )
    )

    suspend fun getUsagePieChart(
        session: DialogSession,
        connection: ManagedConnection?,
        rangeType: String,
        dateLabel: String,
        dataType: String = "all"
    ): Result<UsagePieChartResponse> = post(
        "/webapp/UsageHistory/getPieChartInfo",
        session,
        connection,
        mapOf(
            "rangeType" to rangeType,
            "dataType" to dataType,
            "startDate" to dateLabel,
            "endDate" to dateLabel,
            "initialCall" to "true"
        )
    )

    suspend fun getAccountTransactions(
        session: DialogSession,
        connection: ManagedConnection?,
        filterType: String = "credit"
    ): Result<TransactionsResponse> {
        val connRef = connection?.connRef?.ifBlank { session.conn } ?: session.conn
        val connType = connection?.connType?.ifBlank { session.connType } ?: session.connType
        return post(
            "/scapp/chargingHistory/getInfoTrans",
            session,
            connection,
            mapOf(
                "type" to connType.uppercase(),
                "usage_type" to filterType,
                "connRef" to connRef
            )
        )
    }

    // ==================== Dialog Payment / Saved Cards (OCP Quick Pay) ====================

    suspend fun listSavedCards(
        session: DialogSession,
        connection: ManagedConnection?
    ): Result<ListCardsResponse> = post(
        route = "/scapp/ocp/listCards",
        session = session,
        activeConnection = connection,
        routeName = "payment",
        includeNoErrorMsg = false
    )

    suspend fun getNumberDetails(
        session: DialogSession,
        connection: ManagedConnection?,
        number: String
    ): Result<NumberDetailsResponse> = post(
        route = "/scapp/bill/getNumberDetails",
        session = session,
        activeConnection = connection,
        extraParams = mapOf("number" to normalizeApiConn(number)),
        routeName = "payment",
        includeNoErrorMsg = false
    )

    suspend fun initiateOcpPayment(
        session: DialogSession,
        connection: ManagedConnection?,
        items: List<BulkPayItem>
    ): Result<PayConfResponse> {
        require(items.isNotEmpty()) { "At least one payment connection is required" }
        val activeConnRef = connection?.connRef?.ifBlank { session.conn } ?: session.conn
        return if (items.size == 1) {
            val item = items.first()
            val amountStr = formatCleanAmount(item.amount)
            post(
                route = "/scapp/ocp/getPayConf",
                session = session,
                activeConnection = connection,
                extraParams = linkedMapOf(
                    "conn_ref" to item.accNo,
                    "conn_lob" to item.lob,
                    "amount" to amountStr,
                    "pay_by" to "ocp",
                    "pay_for" to item.payFor,
                    "conn_type" to item.connType,
                    "quick_pay" to "yes",
                    "otherNumber" to item.otherNumber,
                    "request_count" to encryptPaymentAmount(amountStr),
                    "newPayProcess" to "true",
                    "fromDashBoard" to "undefined"
                ),
                routeName = "payment",
                includeNoErrorMsg = false,
                useLongTimeout = true
            )
        } else {
            val total = items.sumOf { it.amount }
            val totalFormatted = String.format(Locale.US, "%.2f", total)
            val totalPlain = formatCleanAmount(total)
            val dataJson = json.encodeToString(items)
            post(
                route = "/scapp/ocp/getPayConfMore",
                session = session,
                activeConnection = connection,
                extraParams = linkedMapOf(
                    "conn_ref" to activeConnRef,
                    "total_amount" to totalFormatted,
                    "data" to dataJson,
                    "pay_by" to "ocp",
                    "quick_pay" to "yes",
                    "request_count" to encryptPaymentAmount(totalPlain),
                    "newPayProcess" to "true",
                    "fromDashBoard" to "undefined"
                ),
                routeName = "payment",
                includeNoErrorMsg = false,
                useLongTimeout = true
            )
        }
    }

    suspend fun executeOcpDoPay(
        session: DialogSession,
        connection: ManagedConnection?,
        invId: String,
        payConf: PayConfResponse
    ): Result<DoPayResponse> = post(
        route = "/scapp/ocp/doPay",
        session = session,
        activeConnection = connection,
        extraParams = linkedMapOf(
            "inv_id" to invId,
            "url" to payConf.url,
            "newPayProcess" to "true",
            "api_trn_id" to payConf.apiTrnId,
            "trn_id" to payConf.trnId
        ),
        routeName = "payment",
        includeNoErrorMsg = false,
        useLongTimeout = true
    )

    suspend fun getCardPaymentStatus(
        session: DialogSession,
        connection: ManagedConnection?,
        trnId: String
    ): Result<CardPaymentStatusResponse> {
        val connRef = connection?.connRef?.ifBlank { session.conn } ?: session.conn
        return post(
            route = "/scapp/ocp/getCardPaymentStatus",
            session = session,
            activeConnection = connection,
            extraParams = linkedMapOf(
                "conn_ref" to connRef,
                "trnsc_id" to trnId,
                "hasOffer" to "null"
            ),
            routeName = "payment",
            includeNoErrorMsg = false,
            useLongTimeout = true
        )
    }

    // ==================== Package, Recommended Pack & Offer Activation ====================

    suspend fun activateCatalogPackage(
        session: DialogSession,
        connection: ManagedConnection?,
        kind: PackageCatalogKind,
        plan: DialogPackageItem
    ): Result<PackageActivateResponse> {
        val route = when (kind) {
            PackageCatalogKind.DATA -> "/webapp/dataPackages/actDeactPack"
            PackageCatalogKind.COMBO -> "/webapp/comboPackages/actDeactPack"
            PackageCatalogKind.VOICE -> "/webapp/voicePackages/actDeactPack"
            PackageCatalogKind.POWER_PLAN -> "/webapp/PowerPlan/actDeactPack"
        }
        val actionsJson = plan.actions?.toString()
            ?: """{"id":"${plan.packageCode?.toString()?.trim('"').orEmpty()}","action":"activate"}"""
        val extras = linkedMapOf(
            "actions" to actionsJson,
            "activeStatus" to plan.activeStatus.toString()
        )
        if (kind == PackageCatalogKind.COMBO || kind == PackageCatalogKind.VOICE) {
            val priceClean = formatCleanAmount(plan.numericPrice)
            if (plan.numericPrice > 0.0) {
                extras["sortAmount"] = priceClean
            }
        }
        if (kind == PackageCatalogKind.POWER_PLAN && !plan.packType.isNullOrBlank()) {
            extras["packType"] = plan.packType
        }
        return post(
            route = route,
            session = session,
            activeConnection = connection,
            extraParams = extras,
            routeName = "inAppWebView",
            includeNoErrorMsg = false
        )
    }

    suspend fun activateRecommendedPackage(
        session: DialogSession,
        connection: ManagedConnection?,
        pack: RecommendedPackageItem
    ): Result<PackageActivateResponse> {
        val cleanPrice = pack.price.trim().ifBlank {
            Regex("[\\d,.]+").find(pack.displayPrice)?.value?.replace(",", "").orEmpty()
        }
        return post(
            route = "/webapp/ProductCatalog/actDeactPack",
            session = session,
            activeConnection = connection,
            extraParams = linkedMapOf(
                "catalog_id" to pack.packCode,
                "action" to "activate",
                "price" to cleanPrice,
                "validity" to pack.validity,
                "quota" to pack.amount
            ),
            routeName = "home",
            includeNoErrorMsg = false
        )
    }

    suspend fun getNboOfferDetails(
        session: DialogSession,
        connection: ManagedConnection?,
        offerId: String
    ): Result<NboOfferDetailsResponse> = post(
        route = "/webapp/OfferUtilization/getNboDetails",
        session = session,
        activeConnection = connection,
        extraParams = mapOf("offerId" to offerId),
        routeName = "inAppWebView",
        includeNoErrorMsg = false
    )

    suspend fun activateNboOffer(
        session: DialogSession,
        connection: ManagedConnection?,
        offer: NboOffer,
        details: NboOfferDetailsData?
    ): Result<PackageActivateResponse> {
        val connRef = connection?.connRef?.ifBlank { session.conn } ?: session.conn
        val priceNum = details?.numericValue?.takeIf { it > 0.0 } ?: extractOfferPrice(offer)
        val offerValue = if (priceNum > 0.0) formatCleanAmount(priceNum) else ""
        val offerName = details?.title?.takeIf(String::isNotBlank) ?: offer.title
        return post(
            route = "/webapp/OfferUtilization/activateNbo",
            session = session,
            activeConnection = connection,
            extraParams = linkedMapOf(
                "offerId" to offer.offerId,
                "offerValue" to offerValue,
                "offerName" to offerName,
                "idType" to connRef
            ),
            routeName = "inAppWebView",
            includeNoErrorMsg = false
        )
    }
}
