package lk.dialog.m3e.widget

import android.content.Context
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import lk.dialog.m3e.data.ConnectionDashboardCache
import lk.dialog.m3e.data.DataDetailGroup
import lk.dialog.m3e.data.DataPackItem
import lk.dialog.m3e.data.DialogApiClient
import lk.dialog.m3e.data.DialogCache
import lk.dialog.m3e.data.ManagedConnection
import lk.dialog.m3e.data.NboOffer
import lk.dialog.m3e.data.SessionStore
import lk.dialog.m3e.data.UsageTabView
import lk.dialog.m3e.data.formatNumber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

data class WidgetDataPack(
    val title: String,
    val balance: String,
    val total: String?,
    val validity: String?,
    val progressPercent: Int?,
    val isUnlimited: Boolean
)

data class WidgetSnapshot(
    val isConfigured: Boolean,
    val connRef: String,
    val displayName: String,
    val formattedNumber: String,
    val typeBadge: String,
    val isPostpaid: Boolean,
    val balanceLabel: String,
    val balanceValue: String,
    val balanceSub: String,
    val ctaLabel: String,
    val dataHeadline: String,
    val dataSub: String,
    val activePacks: List<WidgetDataPack>,
    val depletedCount: Int,
    val topProgressPercent: Int?,
    val voiceSummary: String,
    val voiceSub: String,
    val smsSummary: String,
    val smsSub: String,
    val offers: List<NboOffer>,
    val updatedTime: String
)

object WidgetDataHelper {

    fun resolveConnection(context: Context, appWidgetId: Int): Pair<String, ManagedConnection?> {
        val pinnedRef = WidgetPrefs.getPinnedConnRef(context, appWidgetId)
        return resolveByPinnedRef(context, pinnedRef)
    }

    fun resolveQsTileConnection(context: Context): Pair<String, ManagedConnection?> {
        val pinnedRef = WidgetPrefs.getQsTileConnRef(context)
        return resolveByPinnedRef(context, pinnedRef)
    }

    private fun resolveByPinnedRef(context: Context, pinnedRef: String): Pair<String, ManagedConnection?> {
        val store = SessionStore(context)
        val cache = DialogCache(context)
        val session = store.loadSession()
        val conns = cache.loadGlobalMeta()?.connections.orEmpty()
        val activeRef = WidgetPrefs.getActiveConnRef(context)

        val chosen = when {
            pinnedRef.isNotBlank() -> conns.find { it.connRef == pinnedRef }
            activeRef.isNotBlank() -> conns.find { it.connRef == activeRef }
            else -> null
        } ?: conns.find { it.primaryNumber }
            ?: conns.find { it.connRef == session.conn }
            ?: conns.firstOrNull()

        val ref = chosen?.connRef?.ifBlank { pinnedRef.ifBlank { session.conn } }
            ?: pinnedRef.ifBlank { session.conn }
        return ref to chosen
    }

    fun loadSnapshot(context: Context, appWidgetId: Int): WidgetSnapshot {
        val (connRef, conn) = resolveConnection(context, appWidgetId)
        return loadSnapshotForConnection(context, connRef, conn).first
    }

    fun loadQsTileSnapshot(context: Context): Pair<WidgetSnapshot, Long> {
        val (connRef, conn) = resolveQsTileConnection(context)
        return loadSnapshotForConnection(context, connRef, conn)
    }

    private fun loadSnapshotForConnection(
        context: Context,
        connRef: String,
        conn: ManagedConnection?
    ): Pair<WidgetSnapshot, Long> {
        val store = SessionStore(context)
        val cache = DialogCache(context)
        val session = store.loadSession()
        if (!session.isConfigured) {
            return WidgetSnapshot(
                isConfigured = false,
                connRef = "",
                displayName = "Dialog M3E",
                formattedNumber = "Tap to sign in",
                typeBadge = "NOT LINKED",
                isPostpaid = false,
                balanceLabel = "Session Required",
                balanceValue = "Sign in",
                balanceSub = "Open app to connect",
                ctaLabel = "Open",
                dataHeadline = "—",
                dataSub = "Not signed in",
                activePacks = emptyList(),
                depletedCount = 0,
                topProgressPercent = null,
                voiceSummary = "—",
                voiceSub = "No pack",
                smsSummary = "—",
                smsSub = "No pack",
                offers = emptyList(),
                updatedTime = "Tap to configure"
            ) to 0L
        }

        val dash = if (connRef.isNotBlank()) cache.loadDashboard(connRef) else null
        val blurPersonal = store.loadPreferences().blurPersonalInfo

        val displayName = if (blurPersonal) {
            val rawName = conn?.displayName?.trim().orEmpty()
            val first = rawName.firstOrNull { it.isLetterOrDigit() }?.uppercaseChar() ?: 'D'
            "${first}•••••"
        } else {
            conn?.displayName?.ifBlank { formatNumber(connRef) }
                ?: if (connRef.isNotBlank()) formatNumber(connRef) else "Dialog"
        }
        val formattedNumber = when {
            blurPersonal -> "077 ••• ••••"
            connRef.isNotBlank() -> formatNumber(connRef)
            else -> ""
        }

        val usageInfo = dash?.usageInfo
        val moneyTab = usageInfo?.tabViews?.find { it.key.equals("money", true) }
        val dataTab = usageInfo?.tabViews?.find { it.key.equals("data", true) }
        val voiceTab = usageInfo?.tabViews?.find { it.key.equals("voice", true) }
        val smsTab = usageInfo?.tabViews?.find { it.key.equals("sms", true) }
        val prepaidCard = moneyTab?.dataList?.firstOrNull()
        val billData = dash?.billData

        val isPostpaid = billData != null || conn?.connType.equals("POSTPAID", ignoreCase = true)
        val isHybrid = conn?.effectiveHybrid == true || (billData != null && prepaidCard != null)
        val typeBadge = when {
            isHybrid -> "HYBRID"
            conn?.lob.equals("LTE", ignoreCase = true) -> "LTE"
            isPostpaid -> "POSTPAID"
            else -> "PREPAID"
        }

        val balanceLabel: String
        val balanceValue: String
        val balanceSub: String
        if (isPostpaid && billData != null) {
            balanceLabel = "Total Payable"
            balanceValue = billData.payable?.let { String.format(Locale.US, "Rs. %.2f", it) } ?: "Rs. 0.00"
            val usageStr = billData.currentUsage?.let { "Usage Rs. $it" }
                ?: billData.current?.let { String.format(Locale.US, "Usage Rs. %.2f", it) }
            balanceSub = when {
                isHybrid && !prepaidCard?.quota.isNullOrBlank() -> "Prepaid ${prepaidCard.quota}"
                !usageStr.isNullOrBlank() -> usageStr
                else -> billData.billPeriod ?: "Active cycle"
            }
        } else {
            balanceLabel = prepaidCard?.name?.ifBlank { "Prepaid Balance" } ?: "Prepaid Balance"
            balanceValue = prepaidCard?.quota?.ifBlank { "Rs. —" } ?: "Rs. —"
            balanceSub = prepaidCard?.subText?.ifBlank { formattedNumber } ?: formattedNumber
        }

        // Classify and sort data packs (hide 0 MB depleted packs from primary widget slots)
        val dataDetails: List<DataDetailGroup> = dash?.dataDetails.orEmpty()
        val classified = dataDetails.flatMap { group ->
            group.packUsageData.map { pack ->
                val unlimited = pack.balance.contains("unlimited", ignoreCase = true)
                val mb = if (unlimited) null else parseDataSizeMb(pack.balance)
                val depleted = !unlimited && (mb != null && mb <= 0.001)
                Triple(group.title.trim(), pack, Pair(mb, unlimited to depleted))
            }
        }

        val activeRaw = classified
            .filterNot { it.third.second.second }
            .sortedWith(
                compareBy<Triple<String, DataPackItem, Pair<Double?, Pair<Boolean, Boolean>>>> { it.third.second.first }
                    .thenByDescending { it.third.first ?: 0.0 }
            )
        val depletedCount = classified.count { it.third.second.second }

        val activePacks = activeRaw.map { (groupTitle, pack, meta) ->
            val isUnlimited = meta.second.first
            val hasProgress = pack.showProgress && !pack.packageTotal.isNullOrBlank() && !isUnlimited
            val pct = if (hasProgress) (computeProgress(pack) * 100f).roundToInt().coerceIn(0, 100) else null
            val title = pack.packageName.trim()
                .ifBlank { pack.tabTitleName?.trim() ?: groupTitle.ifBlank { "Data Pack" } }
            WidgetDataPack(
                title = title,
                balance = pack.balance.ifBlank { "0 MB" },
                total = pack.packageTotal?.takeIf { pack.showPackTotal && it.isNotBlank() },
                validity = pack.validity?.takeIf(String::isNotBlank),
                progressPercent = pct,
                isUnlimited = isUnlimited
            )
        }

        val totalMb = activeRaw.mapNotNull { it.third.first }.sum()
        val unlimitedCount = activeRaw.count { it.third.second.first }
        val fallbackData = if (classified.isEmpty()) {
            dataTab?.dataList.orEmpty().firstOrNull { !isZeroQuota(it.quota) }
        } else null

        val dataHeadline = when {
            totalMb > 0.001 -> formatDataMb(totalMb)
            unlimitedCount > 0 -> "Unlimited"
            fallbackData != null -> fallbackData.quota.ifBlank { "—" }
            dash == null -> "Tap refresh"
            else -> "0 MB"
        }

        val dataSub = when {
            totalMb > 0.001 && unlimitedCount > 0 -> "+ Unlimited"
            activePacks.size > 1 -> "${activePacks.size} active packs"
            activePacks.size == 1 -> activePacks.first().validity?.let { "$it left" } ?: "Active"
            fallbackData != null -> "Active"
            depletedCount > 0 -> "$depletedCount used up"
            dash == null -> "Not synced"
            else -> "No active data"
        }

        val topProgress = activePacks.firstOrNull { it.progressPercent != null }?.progressPercent

        val (voiceSummary, voiceSub) = extractSimpleSummaryWithSub(voiceTab)
        val (smsSummary, smsSub) = extractSimpleSummaryWithSub(smsTab)

        val updatedTime = dash?.savedAtMs?.takeIf { it > 0L }?.let { ms ->
            SimpleDateFormat("h:mm a", Locale.US).format(Date(ms))
        } ?: "Tap refresh"

        return WidgetSnapshot(
            isConfigured = true,
            connRef = connRef,
            displayName = displayName,
            formattedNumber = formattedNumber,
            typeBadge = typeBadge,
            isPostpaid = isPostpaid,
            balanceLabel = balanceLabel,
            balanceValue = balanceValue,
            balanceSub = balanceSub,
            ctaLabel = if (isPostpaid) "Pay Bill" else "Reload",
            dataHeadline = dataHeadline,
            dataSub = dataSub,
            activePacks = activePacks,
            depletedCount = depletedCount,
            topProgressPercent = topProgress,
            voiceSummary = voiceSummary,
            voiceSub = voiceSub,
            smsSummary = smsSummary,
            smsSub = smsSub,
            offers = dash?.offers.orEmpty(),
            updatedTime = updatedTime
        ) to (dash?.savedAtMs ?: 0L)
    }

    /**
     * Conservative background refresh designed for hourly widget updates and Quick Settings tile sync.
     * - Skips network calls completely if cached data is fresher than [minAgeMs].
     * - Fetches only the minimal endpoints needed (`getUsageInfo` + `getDataUsageInfo`, plus
     *   `getBill` only for postpaid/hybrid when requested and `getOffers` only when an Offers widget needs it).
     */
    suspend fun refreshConnectionInBackground(
        context: Context,
        connRefOverride: String? = null,
        includeOffers: Boolean = false,
        includeBill: Boolean = true,
        includeConnDetails: Boolean = false,
        minAgeMs: Long = 0L
    ): Boolean {
        val store = SessionStore(context)
        val cache = DialogCache(context)
        val session = store.loadSession()
        if (!session.isConfigured) return false

        val meta = cache.loadGlobalMeta()
        val conns = meta?.connections.orEmpty()
        val targetRef = connRefOverride?.takeIf(String::isNotBlank)
            ?: WidgetPrefs.getActiveConnRef(context).takeIf(String::isNotBlank)
            ?: conns.find { it.primaryNumber }?.connRef
            ?: session.conn

        val existing = if (targetRef.isNotBlank()) cache.loadDashboard(targetRef) else null
        if (minAgeMs > 0L && existing != null && existing.savedAtMs > 0L) {
            val ageMs = System.currentTimeMillis() - existing.savedAtMs
            if (ageMs in 0 until minAgeMs) {
                return false
            }
        }

        val api = DialogApiClient(sessionStore = store)
        val activeSession = if (session.jwt.isBlank() && session.hasRefreshCredentials) {
            api.refreshAccessToken(session).getOrNull() ?: return false
        } else {
            session
        }

        val conn = conns.find { it.connRef == targetRef } ?: ManagedConnection(
            connRef = targetRef,
            connType = activeSession.connType,
            lob = activeSession.lob,
            nic = activeSession.nic,
            isHybrid = activeSession.isHybrid
        )

        return try {
            coroutineScope {
                val usageDef = async { api.getUsageInfo(activeSession, conn) }
                val detailDef = async { api.getDataUsageInfo(activeSession, conn) }
                val connDetDef = if (includeConnDetails) async { api.getConnDetails(activeSession, conn) } else null
                val offersDef = if (includeOffers) async { api.getOffers(activeSession, conn) } else null

                val usageData = usageDef.await().getOrNull()?.data
                val detailRes = detailDef.await()
                val detailGroups = detailRes.getOrNull()?.data?.detailData.orEmpty()
                val connDet = connDetDef?.await()?.getOrNull()?.data ?: existing?.connDetails
                val offersRes = offersDef?.await()
                val offersData = offersRes?.getOrNull()?.data
                val offerList = (offersData?.allOffers?.ifEmpty { offersData.latestOffers }).orEmpty()

                val shouldFetchBill = includeBill && (
                    conn.connType.equals("POSTPAID", ignoreCase = true) ||
                        conn.effectiveHybrid ||
                        connDet?.type.equals("POSTPAID", ignoreCase = true)
                    )

                val billData = if (shouldFetchBill) {
                    api.getBill(
                        session = activeSession,
                        connection = conn,
                        subCat = connDet?.subCategory ?: "REGULAR",
                        brcode = connDet?.billRunCode ?: "BR01"
                    ).getOrNull()?.data
                } else null

                if (usageData == null && !detailRes.isSuccess && billData == null && offersRes?.isSuccess != true) {
                    return@coroutineScope false
                }

                val updated = ConnectionDashboardCache(
                    connRef = conn.connRef,
                    connDetails = connDet,
                    usageInfo = usageData ?: existing?.usageInfo,
                    dataDetails = if (detailRes.isSuccess) detailGroups else existing?.dataDetails.orEmpty(),
                    billData = if (shouldFetchBill) (billData ?: existing?.billData) else existing?.billData,
                    offers = if (offersRes?.isSuccess == true) offerList else existing?.offers.orEmpty(),
                    offersCountdownMs = offersData?.time ?: existing?.offersCountdownMs ?: 0L,
                    banners = existing?.banners.orEmpty(),
                    services = existing?.services.orEmpty(),
                    recommendedPackages = existing?.recommendedPackages.orEmpty(),
                    videoQualitySdActive = existing?.videoQualitySdActive,
                    savedAtMs = System.currentTimeMillis()
                )
                cache.saveDashboard(updated)
                true
            }
        } catch (_: Throwable) {
            false
        }
    }

    private fun extractSimpleSummaryWithSub(tab: UsageTabView?): Pair<String, String> {
        val active = tab?.dataList.orEmpty().filterNot { isZeroQuota(it.quota) }
        val first = active.firstOrNull() ?: return "—" to "No pack"
        val valText = first.quota.ifBlank { "—" }
        val sub = when {
            active.size > 1 -> "${active.size} active"
            first.name.isNotBlank() -> first.name
            !first.subText.isNullOrBlank() -> first.subText
            else -> "Active"
        }
        return valText to sub
    }

    private fun isZeroQuota(raw: String?): Boolean {
        if (raw.isNullOrBlank()) return true
        if (raw.contains("unlimited", ignoreCase = true)) return false
        val m = Regex("([\\d,.]+)").find(raw) ?: return false
        val num = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return false
        return num <= 0.0001
    }

    private fun computeProgress(pack: DataPackItem): Float {
        if (pack.progress > 1f) return (pack.progress / 100f).coerceIn(0f, 1f)
        if (pack.progress > 0f) return pack.progress.coerceIn(0f, 1f)
        val balMb = parseDataSizeMb(pack.balance) ?: return 0f
        val totMb = parseDataSizeMb(pack.packageTotal) ?: return 0f
        if (totMb <= 0.0) return 0f
        return (balMb / totMb).toFloat().coerceIn(0f, 1f)
    }

    private fun parseDataSizeMb(raw: String?): Double? {
        if (raw.isNullOrBlank()) return null
        val m = Regex("([\\d,.]+)\\s*(TB|GB|MB|KB)", RegexOption.IGNORE_CASE).find(raw) ?: return null
        val num = m.groupValues[1].replace(",", "").toDoubleOrNull() ?: return null
        return when (m.groupValues[2].uppercase(Locale.US)) {
            "TB" -> num * 1024.0 * 1024.0
            "GB" -> num * 1024.0
            "MB" -> num
            "KB" -> num / 1024.0
            else -> num
        }
    }

    private fun formatDataMb(mb: Double): String {
        return when {
            mb >= 1024.0 -> {
                val gb = mb / 1024.0
                val rounded = gb.roundToInt()
                if (abs(gb - rounded) < 0.005) "$rounded GB"
                else "${String.format(Locale.US, "%.2f", gb).trimEnd('0').trimEnd('.')} GB"
            }
            mb >= 1.0 -> {
                val rounded = mb.roundToInt()
                if (abs(mb - rounded) < 0.05) "$rounded MB"
                else String.format(Locale.US, "%.1f MB", mb)
            }
            mb > 0.0 -> "${(mb * 1024.0).roundToInt()} KB"
            else -> "0 MB"
        }
    }
}
