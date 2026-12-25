package lk.dialog.m3e.data

import android.content.Context
import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.URLDecoder
import java.nio.charset.StandardCharsets

class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("dialog_m3e_session", Context.MODE_PRIVATE)

    fun loadSession(): DialogSession {
        return DialogSession(
            jwt = prefs.getString("jwt", "") ?: "",
            refreshToken = prefs.getString("refreshToken", "") ?: "",
            lastTokenRefreshMs = prefs.getLong("lastTokenRefreshMs", 0L),
            conn = prefs.getString("conn", "") ?: "",
            appId = prefs.getString("appId", "") ?: "",
            nic = prefs.getString("nic", "") ?: "",
            imsi = prefs.getString("imsi", "") ?: "",
            walletId = prefs.getString("walletId", "") ?: "",
            deviceId = prefs.getString("deviceId", "") ?: "",
            lob = prefs.getString("lob", "MOBILE") ?: "MOBILE",
            connType = prefs.getString("connType", "PREPAID") ?: "PREPAID",
            isHybrid = prefs.getBoolean("isHybrid", false)
        )
    }

    fun saveSession(session: DialogSession) {
        val decoded = SessionParser.decodeJwt(session.jwt)
        val effectiveAppId = session.appId.ifBlank { decoded?.subject.orEmpty() }
        prefs.edit()
            .putString("jwt", session.jwt.trim())
            .putString("refreshToken", session.refreshToken.trim())
            .putLong("lastTokenRefreshMs", session.lastTokenRefreshMs)
            .putString("conn", normalizeApiConn(session.conn))
            .putString("appId", effectiveAppId.trim())
            .putString("nic", session.nic.trim())
            .putString("imsi", session.imsi.trim())
            .putString("walletId", session.walletId.trim())
            .putString("deviceId", session.deviceId.trim())
            .putString("lob", session.lob.ifBlank { "MOBILE" }.uppercase())
            .putString("connType", session.connType.ifBlank { "PREPAID" }.uppercase())
            .putBoolean("isHybrid", session.isHybrid)
            .apply()
    }

    fun clearSession() {
        prefs.edit()
            .remove("jwt")
            .remove("refreshToken")
            .remove("lastTokenRefreshMs")
            .remove("conn")
            .remove("appId")
            .remove("nic")
            .remove("imsi")
            .remove("walletId")
            .remove("deviceId")
            .remove("lob")
            .remove("connType")
            .remove("isHybrid")
            .apply()
    }

    fun loadPreferences(): AppPreferences {
        val themeName = prefs.getString("theme", ThemePreference.SYSTEM.name) ?: ThemePreference.SYSTEM.name
        val theme = runCatching { ThemePreference.valueOf(themeName) }.getOrDefault(ThemePreference.SYSTEM)
        val useDynamic = if (prefs.contains("useDynamicColor_v2")) {
            prefs.getBoolean("useDynamicColor_v2", true)
        } else {
            true
        }
        return AppPreferences(
            theme = theme,
            useDynamicColor = useDynamic,
            hideAds = prefs.getBoolean("hideAds", false),
            requirePaymentAuth = prefs.getBoolean("requirePaymentAuth", false),
            blurPersonalInfo = prefs.getBoolean("blurPersonalInfo", false)
        )
    }

    fun savePreferences(appPrefs: AppPreferences) {
        prefs.edit()
            .putString("theme", appPrefs.theme.name)
            .putBoolean("useDynamicColor", appPrefs.useDynamicColor)
            .putBoolean("useDynamicColor_v2", appPrefs.useDynamicColor)
            .putBoolean("hideAds", appPrefs.hideAds)
            .putBoolean("requirePaymentAuth", appPrefs.requirePaymentAuth)
            .putBoolean("blurPersonalInfo", appPrefs.blurPersonalInfo)
            .apply()
    }
}

object SessionParser {
    private val lenientJson = DialogNetwork.json
    private val exportPrettyJson = Json { prettyPrint = true }

    /**
     * Serializes the active [DialogSession] into a clean JSON document that can be
     * re-imported 1:1 via Smart Paste or Pick File in Advanced Sign-In.
     */
    fun exportSessionJson(session: DialogSession): String {
        val obj = buildJsonObject {
            if (session.refreshToken.isNotBlank()) put("refreshToken", session.refreshToken.trim())
            if (session.effectiveAppId.isNotBlank()) put("appId", session.effectiveAppId.trim())
            if (session.jwt.isNotBlank()) put("jwt", session.jwt.trim())
            if (session.conn.isNotBlank()) put("conn", normalizeApiConn(session.conn))
            if (session.deviceId.isNotBlank()) put("deviceId", session.deviceId.trim())
            if (session.nic.isNotBlank()) put("nic", session.nic.trim())
            if (session.imsi.isNotBlank()) put("imsi", session.imsi.trim())
            if (session.walletId.isNotBlank()) put("walletId", session.walletId.trim())
            if (session.lob.isNotBlank()) put("lob", session.lob.trim())
            if (session.connType.isNotBlank()) put("connType", session.connType.trim())
            if (session.isHybrid) put("isHybrid", true)
        }
        return exportPrettyJson.encodeToString(obj)
    }

    fun decodeJwt(jwt: String): JwtMetadata? {
        val parts = jwt.trim().split(".")
        if (parts.size < 2) return null
        return runCatching {
            val payloadBytes = Base64.decode(parts[1], Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
            val obj = lenientJson.parseToJsonElement(String(payloadBytes, StandardCharsets.UTF_8)).jsonObject
            JwtMetadata(
                subject = obj["sub"]?.jsonPrimitive?.contentOrNull,
                issuedAtEpochSec = obj["iat"]?.jsonPrimitive?.contentOrNull?.toLongOrNull(),
                expiresAtEpochSec = obj["exp"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
            )
        }.getOrNull()
    }

    private val uuidRegex = Regex("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")

    /**
     * Parses any of:
     * 1. One or more JSON / JSONL session lines (extracts JWT + refreshToken + appId + conn)
     * 2. A raw URL-encoded form request body (e.g. refreshToken=...&appId=...&token=eyJ...)
     * 3. A bare JWT token (eyJ...) or bare Refresh Token UUID
     * 4. A JSON object (including authProxy/actualizar or authProxy/validateAuth responses)
     */
    fun parseSmartInput(input: String, base: DialogSession = DialogSession()): DialogSession {
        val trimmed = input.trim()
        if (trimmed.isEmpty()) return base

        // Case 1: bare JWT
        if (trimmed.startsWith("eyJ") && !trimmed.contains("=") && !trimmed.contains("\n") && trimmed.count { it == '.' } == 2) {
            val meta = decodeJwt(trimmed)
            return base.copy(
                jwt = trimmed,
                appId = meta?.subject ?: base.appId
            )
        }

        // Case 1b: bare UUID (treat as refreshToken; if refreshToken already matches or exists and appId is blank, fill appId)
        if (uuidRegex.matches(trimmed)) {
            return if (base.refreshToken.isBlank() || base.appId.isNotBlank()) {
                base.copy(refreshToken = trimmed)
            } else {
                base.copy(appId = trimmed)
            }
        }

        // Case 2a: Whole multi-line or compact JSON object (e.g. exported dialog-m3e-session.json)
        if (trimmed.startsWith("{") && trimmed.endsWith("}")) {
            val wholeParsed = runCatching {
                val obj = lenientJson.parseToJsonElement(trimmed).jsonObject
                val nestedData = obj["data"] as? JsonObject
                when {
                    nestedData != null && (nestedData.containsKey("refreshToken") || nestedData.containsKey("token") || nestedData.containsKey("jwt")) ->
                        mergeJsonObject(nestedData, base)
                    obj.containsKey("token") || obj.containsKey("jwt") ||
                        obj.containsKey("refreshToken") || obj.containsKey("refresh_token") ->
                        mergeJsonObject(obj, base)
                    else -> null
                }
            }.getOrNull()
            if (wholeParsed != null) return wholeParsed
        }

        // Case 2b: JSONL lines or single JSON object (collect best values across all lines)
        var current = base
        var matchedAny = false
        for (line in trimmed.lineSequence()) {
            val l = line.trim()
            if (l.startsWith("{") && l.endsWith("}")) {
                runCatching {
                    val obj = lenientJson.parseToJsonElement(l).jsonObject
                    val reqBody = obj["requestBody"]?.jsonPrimitive?.contentOrNull
                    if (!reqBody.isNullOrBlank() && reqBody.contains("=")) {
                        current = mergeFormBody(reqBody, current)
                        matchedAny = true
                    }
                    val respBody = obj["responseBody"]?.jsonPrimitive?.contentOrNull
                    if (!respBody.isNullOrBlank() && respBody.trimStart().startsWith("{")) {
                        runCatching {
                            val respObj = lenientJson.parseToJsonElement(respBody).jsonObject
                            val dataObj = (respObj["data"] as? JsonObject) ?: respObj
                            if (dataObj.containsKey("refreshToken") || dataObj.containsKey("refresh_token") ||
                                (dataObj.containsKey("token") && dataObj.containsKey("uuid"))
                            ) {
                                current = mergeJsonObject(dataObj, current)
                                matchedAny = true
                            }
                        }
                    }
                    val nestedData = obj["data"] as? JsonObject
                    if (nestedData != null && (nestedData.containsKey("refreshToken") || nestedData.containsKey("token"))) {
                        current = mergeJsonObject(nestedData, current)
                        matchedAny = true
                    } else if (obj.containsKey("token") || obj.containsKey("jwt") ||
                        obj.containsKey("refreshToken") || obj.containsKey("refresh_token")
                    ) {
                        current = mergeJsonObject(obj, current)
                        matchedAny = true
                    }
                }
            }
        }
        if (matchedAny) return current

        // Case 3: raw URL-encoded form body (or logcat REQ body=... line)
        val bodyPart = trimmed.substringAfter("REQ body=", trimmed)
        if (bodyPart.contains("=")) {
            return mergeFormBody(bodyPart, base)
        }

        return base
    }

    private fun mergeFormBody(form: String, base: DialogSession): DialogSession {
        val params = mutableMapOf<String, String>()
        for (pair in form.split("&")) {
            val idx = pair.indexOf('=')
            if (idx <= 0) continue
            val k = decodeUrl(pair.substring(0, idx))
            val v = decodeUrl(pair.substring(idx + 1))
            if (v.isNotBlank() && v != "null" && v != "undefined") {
                params[k] = v
            }
        }
        val jwt = params["token"] ?: base.jwt
        val refreshToken = params["refreshToken"] ?: params["refresh_token"] ?: base.refreshToken
        val meta = decodeJwt(jwt)
        val deviceId = params["device_id"] ?: params["id"]?.takeIf { it.all(Char::isDigit) } ?: base.deviceId
        return base.copy(
            jwt = jwt,
            refreshToken = refreshToken,
            conn = params["conn"]?.let(::normalizeApiConn) ?: base.conn,
            appId = params["appId"] ?: params["uuid"] ?: meta?.subject ?: base.appId,
            nic = params["nic"] ?: base.nic,
            imsi = params["imsi"] ?: base.imsi,
            walletId = params["walletId"] ?: base.walletId,
            deviceId = deviceId,
            lob = params["lob"] ?: base.lob,
            connType = params["connType"] ?: base.connType,
            isHybrid = params["isHybrid"]?.equals("true", ignoreCase = true) ?: base.isHybrid
        )
    }

    private fun mergeJsonObject(obj: JsonObject, base: DialogSession): DialogSession {
        fun str(key: String) = obj[key]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() && it != "null" }
        val jwt = str("jwt") ?: str("token") ?: base.jwt
        val refreshToken = str("refreshToken") ?: str("refresh_token") ?: base.refreshToken
        val meta = decodeJwt(jwt)
        return base.copy(
            jwt = jwt,
            refreshToken = refreshToken,
            conn = (str("conn") ?: base.conn).let(::normalizeApiConn),
            appId = str("appId") ?: str("uuid") ?: meta?.subject ?: base.appId,
            nic = str("nic") ?: base.nic,
            imsi = str("imsi") ?: base.imsi,
            walletId = str("walletId") ?: base.walletId,
            deviceId = str("deviceId") ?: str("device_id") ?: base.deviceId,
            lob = str("lob") ?: base.lob,
            connType = str("connType") ?: base.connType,
            isHybrid = obj["isHybrid"]?.jsonPrimitive?.booleanOrNull
                ?: str("isHybrid")?.equals("true", ignoreCase = true)
                ?: base.isHybrid
        )
    }

    private fun decodeUrl(s: String): String =
        runCatching { URLDecoder.decode(s, "UTF-8") }.getOrDefault(s)
}
