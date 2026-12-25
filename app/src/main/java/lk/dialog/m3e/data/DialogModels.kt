package lk.dialog.m3e.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.text.NumberFormat
import java.util.Locale

@Serializable
data class DialogSession(
    val jwt: String = "",
    val refreshToken: String = "",
    val lastTokenRefreshMs: Long = 0L,
    val conn: String = "",
    val appId: String = "",
    val nic: String = "",
    val imsi: String = "",
    val walletId: String = "",
    val deviceId: String = "",
    val lob: String = "MOBILE",
    val connType: String = "PREPAID",
    val isHybrid: Boolean = false
) {
    val effectiveAppId: String
        get() = appId.ifBlank { SessionParser.decodeJwt(jwt)?.subject.orEmpty() }

    val hasRefreshCredentials: Boolean
        get() = refreshToken.isNotBlank() && effectiveAppId.isNotBlank()

    val isConfigured: Boolean
        get() = (jwt.isNotBlank() && conn.isNotBlank()) || hasRefreshCredentials

    val serviceType: String
        get() = "${lob.lowercase()}_${connType.lowercase()}"
}

enum class ThemePreference { SYSTEM, LIGHT, DARK }

data class AppPreferences(
    val theme: ThemePreference = ThemePreference.SYSTEM,
    val useDynamicColor: Boolean = true,
    val hideAds: Boolean = false,
    val requirePaymentAuth: Boolean = false,
    val blurPersonalInfo: Boolean = false
)

data class JwtMetadata(
    val subject: String? = null,
    val issuedAtEpochSec: Long? = null,
    val expiresAtEpochSec: Long? = null
) {
    val secondsUntilExpiry: Long?
        get() = expiresAtEpochSec?.let { it - (System.currentTimeMillis() / 1000L) }

    val isExpired: Boolean
        get() = (secondsUntilExpiry ?: Long.MAX_VALUE) <= 0L

    /**
     * Proactively renew when within 48 hours of expiry (out of the 1,000-hour / 41.7-day JWT lifetime),
     * in addition to reactive renewal on HTTP 401 matching official MyDialog.
     */
    val needsProactiveRefresh: Boolean
        get() = (secondsUntilExpiry ?: Long.MAX_VALUE) <= 48L * 3600L
}

// ==================== Auth Token Refresh (/scapp/authProxy/actualizar) ====================

@Serializable
data class RefreshTokenResponse(
    val success: Boolean = false,
    val data: AuthRefreshData? = null,
    val error: String? = null,
    val info: String? = null,
    val message: String? = null
)

@Serializable
data class AuthRefreshData(
    val token: String = "",
    val refreshToken: String = "",
    val uuid: String = "",
    val walletId: String = "",
    val subs: String = "",
    val username: String = "",
    val connectionList: List<AuthConnectionItem> = emptyList()
)

@Serializable
data class DeviceConfigResponse(
    val success: Boolean = false,
    @SerialName("c_id") val encryptedClientId: String = "",
    val url: String = "",
    val info: String? = null,
    val message: String? = null
)

data class DidLoginConfig(
    val authorizeUrl: String,
    val redirectUrl: String,
    val nonce: String,
    val state: String,
    val clientId: String
)

@Serializable
data class RegisterDeviceResponse(
    val success: Boolean = false,
    val data: RegisterDeviceData? = null
)

@Serializable
data class RegisterDeviceData(
    @SerialName("device_id") val deviceId: JsonPrimitive? = null
) {
    val deviceIdText: String
        get() = deviceId?.contentOrNull?.trim().orEmpty()
}

@Serializable
data class AuthConnectionItem(
    val number: String = "",
    @SerialName("is_primary") val isPrimary: Boolean = false,
    val lob: String = "",
    @SerialName("connection_type") val connectionType: String = "",
    @SerialName("is_hybrid") val isHybrid: Boolean = false,
    @SerialName("identification_number") val identificationNumber: String = "",
    val name: String = "",
    @SerialName("connection_id") val connectionId: String = "",
    @SerialName("contract_id") val contractId: String = ""
)

data class ApiTimingMetric(
    val endpoint: String,
    val statusCode: Int,
    val durationMs: Long,
    val success: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

// ==================== Usage Summary (/scapp/midendProxy/getUsageInfo) ====================

@Serializable
data class UsageInfoResponse(
    val success: Boolean = false,
    val data: UsageInfoData? = null
)

@Serializable
data class UsageInfoData(
    val routes: List<UsageRoute> = emptyList(),
    val tabViews: List<UsageTabView> = emptyList(),
    val activeScreen: String? = null
)

@Serializable
data class UsageRoute(
    val key: String = "",
    val title: String = "",
    val type: String = ""
)

@Serializable
data class UsageTabView(
    val key: String = "",
    val type: String = "",
    val apiFailure: Boolean = false,
    val voiceServiceActive: Boolean = false,
    val is5GVisible: Boolean = false,
    val dataList: List<UsageCardItem> = emptyList(),
    val buttonList: List<UsageActionButton> = emptyList()
)

@Serializable
data class UsageCardItem(
    val code: String? = null,
    val details: Boolean = false,
    val image: String? = null,
    val longCard: Boolean = true,
    val name: String = "",
    val quota: String = "",
    val subText: String? = null,
    val type: String? = null,
    val typeOrder: Int = 0
)

@Serializable
data class UsageActionButton(
    val buttonLabel: String = "",
    val fillButton: Boolean = false,
    val navigation: String? = null,
    val navigationType: String? = null
)

// ==================== Detailed Data Usage (/scapp/midendProxy/getDataUsageInfo) ====================

@Serializable
data class DataUsageDetailResponse(
    val success: Boolean = false,
    val apiFailure: Boolean = false,
    val data: DataUsageDetailPayload? = null
)

@Serializable
data class DataUsageDetailPayload(
    val detailData: List<DataDetailGroup> = emptyList()
)

@Serializable
data class DataDetailGroup(
    val title: String = "",
    val type: String = "",
    val tabOrder: Int = 0,
    val packUsageData: List<DataPackItem> = emptyList()
)

@Serializable
data class DataPackItem(
    val balance: String = "",
    val filledColor: String? = null,
    val infoData: String? = null,
    val packageName: String = "",
    val packageOrder: Int = 0,
    val packageTotal: String? = null,
    val progress: Float = 0f,
    val remainingText: String? = null,
    val showPackTotal: Boolean = true,
    val showProgress: Boolean = true,
    val tabTitleName: String? = null,
    val timeRange: String? = null,
    val validity: String? = null
)

// ==================== Postpaid Bill (/scapp/midendProxy/getBill) ====================

@Serializable
data class BillResponse(
    val success: Boolean = false,
    val data: BillData? = null
)

@Serializable
data class BillData(
    val alertNote: String? = null,
    val billPeriod: String? = null,
    val dueDate: String? = null,
    val dueStates: Boolean = false,
    val current: Double? = null,
    val last: Double? = null,
    val outstanding: Double? = null,
    val payable: Double? = null,
    val currentUsage: String? = null,
    val payNote: String? = null,
    val billData: List<BillCardEntry> = emptyList()
)

@Serializable
data class BillCardEntry(
    val header: String = "",
    val rupee: String = "0",
    val cents: String = "00",
    val payBefore: String? = null,
    val payNote: String? = null
)

// ==================== Connections (/scapp/accountsInfo/GetManageList) ====================

@Serializable
data class ManageConnectionsResponse(
    val success: Boolean = false,
    val data: List<ManagedConnection> = emptyList()
)

@Serializable
data class ManagedConnection(
    @SerialName("conn_ref") val connRef: String = "",
    val connType: String = "PREPAID",
    @SerialName("connection_id") val connectionId: String = "",
    val status: Int = 1,
    val lob: String = "MOBILE",
    @SerialName("loyality_type") val loyaltyType: String = "",
    @SerialName("loyality_status") val loyaltyStatus: String = "",
    val nic: String = "",
    @SerialName("nick_name") val nickName: String = "",
    @SerialName("primary_number") val primaryNumber: Boolean = false,
    val connStatus: String = "",
    val simLanguage: String = "",
    val isHybrid: Boolean = false,
    @SerialName("is_hybrid") val isHybridSnake: Boolean = false,
    @SerialName("contract_id") val contractId: String = ""
) {
    val effectiveHybrid: Boolean get() = isHybrid || isHybridSnake
    val displayName: String get() = nickName.ifBlank { formatNumber(connRef) }
    val serviceType: String get() = "${lob.lowercase()}_${connType.lowercase()}"
    val loyaltyLabel: String
        get() = when {
            loyaltyType.contains("7ST", ignoreCase = true) -> "7 Star"
            loyaltyType.contains("5ST", ignoreCase = true) -> "5 Star"
            loyaltyType.contains("3ST", ignoreCase = true) -> "3 Star"
            loyaltyType.contains("CV", ignoreCase = true) -> "Club Vision"
            loyaltyType.isNotBlank() -> loyaltyType
            else -> ""
        }
}

// ==================== Connection Details (/scapp/midendProxy/getConnDetails) ====================

@Serializable
data class ConnDetailsResponse(
    val success: Boolean = false,
    val data: ConnDetailsData? = null
)

@Serializable
data class ConnDetailsData(
    @SerialName("sub_category") val subCategory: String? = null,
    @SerialName("bill_run_code") val billRunCode: String? = null,
    @SerialName("is_hybrid") val isHybrid: Boolean = false,
    val connStatus: String? = null,
    val type: String? = null,
    val lob: String? = null,
    val user: ConnUser? = null
)

@Serializable
data class ConnUser(
    val name: String? = null,
    val mobile: String? = null,
    val email: String? = null
)

// ==================== Offers (/webapp/OfferUtilization/getNboOffer) ====================

@Serializable
data class NboOffersResponse(
    val success: Boolean = false,
    val data: NboOffersData? = null
)

@Serializable
data class NboOffersData(
    @SerialName("NBOLatestOffers") val latestOffers: List<NboOffer> = emptyList(),
    @SerialName("NBOAllOffers") val allOffers: List<NboOffer> = emptyList(),
    val time: Long = 0L
)

@Serializable
data class NboOffer(
    val offerId: String = "",
    val title: String = "",
    val image: String = ""
)

// ==================== Notifications (/scapp/cmTemplates/getMsgInfoByAllConn) ====================

@Serializable
data class UnreadCountResponse(
    val success: Boolean = false,
    val data: UnreadCountData? = null
)

@Serializable
data class UnreadCountData(
    val total: Int = 0
)

@Serializable
data class NotificationsResponse(
    val success: Boolean = false,
    val data: List<NotificationDateGroup> = emptyList()
)

@Serializable
data class NotificationDateGroup(
    val date: String = "",
    val notification: List<DialogNotification> = emptyList()
)

@Serializable
data class DialogNotification(
    val id: String = "",
    val title: String = "",
    val text: String = "",
    val number: String = "",
    val imageURL: String = "",
    val buttonLabel: String = "",
    val deepLink: String = "",
    val time: String = "",
    val date: String = "",
    val isRead: Boolean = false,
    val isCommon: Boolean = false
)

@Serializable
data class NotificationActionResponse(
    val success: Boolean = false,
    val info: String? = null,
    val title: String? = null,
    val totalNotif: Int = 0,
    val readCount: Int = 0,
    val deleteCount: Int = 0
)

// ==================== Banners & Services ====================

@Serializable
data class DashboardBannersResponse(
    val success: Boolean = false,
    val config: BannerConfig? = null
)

@Serializable
data class BannerConfig(
    val dataList: List<BannerItem> = emptyList()
)

@Serializable
data class BannerItem(
    val imgUrl: String = "",
    val navigationData: BannerNavData? = null
)

@Serializable
data class BannerNavData(
    val navigation: String? = null,
    val navigationType: String? = null
)

@Serializable
data class OtherServicesResponse(
    val success: Boolean = false,
    val type: String? = null,
    val config: OtherServicesConfig? = null
)

@Serializable
data class OtherServicesConfig(
    val header: String? = null,
    val dataList: List<ServiceTileItem> = emptyList()
)

@Serializable
data class ServiceTileItem(
    val icoUrl: String = "",
    val label: String = "",
    val navigationData: JsonObject? = null
)

@Serializable
data class FiveGStatusResponse(
    val success: Boolean = false,
    val isActive: Boolean? = null,
    val description: String? = null,
    val info: String? = null,
    val message: String? = null,
    val data: JsonElement? = null
) {
    /**
     * Dialog's FiveG endpoint backs the Video Quality (SD / HD) toggle:
     * `isActive == true` ("ACT") means SD 360p mode is ON;
     * `isActive == false` ("DEACT") means HD mode is ON.
     */
    val resolvedSdActive: Boolean?
        get() = isActive ?: when (description?.trim()?.uppercase(Locale.US)) {
            "ACT", "ACTIVE", "ON" -> true
            "DEACT", "DEACTIVE", "INACTIVE", "OFF" -> false
            else -> null
        }
}

@Serializable
data class FiveGActionResponse(
    val success: Boolean = false,
    val isActive: Boolean? = null,
    val description: String? = null,
    val title: String? = null,
    val info: String? = null,
    val message: String? = null
)

// ==================== Package Catalogs (/webapp/{dataPackages,comboPackages,voicePackages,PowerPlan}) ====================

enum class PackageCatalogKind(val defaultTitle: String) {
    DATA("Data Packages"),
    COMBO("Combo Packages"),
    VOICE("Voice Packages"),
    POWER_PLAN("Power Plan & Main Packages")
}

@Serializable
data class TabbedPackagesResponse(
    val success: Boolean = false,
    val data: List<PackageTabGroup> = emptyList()
)

@Serializable
data class FlatPackagesResponse(
    val success: Boolean = false,
    val data: List<DialogPackageItem> = emptyList()
)

@Serializable
data class PackageTabGroup(
    val name: String = "",
    val tabId: String = "",
    val items: List<DialogPackageItem> = emptyList()
)

data class PackageQuotaBadge(
    val text: String,
    val iconUrl: String? = null,
    val kind: QuotaKind = QuotaKind.DATA
)

enum class QuotaKind { DATA, VOICE, SMS, BONUS, APP }

@Serializable
data class DialogPackageItem(
    val packageCode: JsonPrimitive? = null,
    @SerialName("pack_code") val packCode: String? = null,
    val name: String = "",
    val packIconUrl: String? = null,
    val price: JsonPrimitive? = null,
    val taxIncluded: Boolean = false,
    val activeStatus: Boolean = false,
    val pendingStatus: Boolean = false,
    val tagLabel: String? = null,
    val validity: JsonElement? = null,
    val volume: List<JsonElement> = emptyList(),
    val voiceData: List<JsonElement> = emptyList(),
    val bonusData: List<JsonElement> = emptyList(),
    val packageDetails: List<JsonElement> = emptyList(),
    val noteData: List<JsonElement> = emptyList(),
    val actions: JsonElement? = null,
    @SerialName("pack_type") val packType: String? = null
) {
    val stableId: String
        get() = listOfNotNull(
            packageCode?.contentOrNull?.takeIf(String::isNotBlank),
            packCode?.takeIf(String::isNotBlank),
            name,
            price?.contentOrNull
        ).joinToString("_")

    val validPackIconUrl: String?
        get() = packIconUrl?.trim()?.takeIf { it.startsWith("http", ignoreCase = true) }
            ?: (volume + voiceData).mapNotNull { extractIconUrl(it) }
                .firstOrNull { isAppClusterIcon(it) }

    val validityText: String
        get() = extractFlexibleText(validity, "text", "value")

    val volumeBadges: List<PackageQuotaBadge>
        get() = volume.mapNotNull { el ->
            val txt = extractFlexibleText(el, "text", "value", "name").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val ico = extractIconUrl(el)
            val kind = if (ico != null && isAppClusterIcon(ico)) QuotaKind.APP else QuotaKind.DATA
            PackageQuotaBadge(txt, ico, kind)
        }

    val voiceBadges: List<PackageQuotaBadge>
        get() = voiceData.mapNotNull { el ->
            val txt = extractFlexibleText(el, "value", "text", "name").takeIf(String::isNotBlank) ?: return@mapNotNull null
            val ico = extractIconUrl(el)
            val lower = txt.lowercase()
            val kind = when {
                ico != null && isAppClusterIcon(ico) -> QuotaKind.APP
                lower.contains("sms") -> QuotaKind.SMS
                lower.contains("gb") || lower.contains("mb") || lower.contains("tb") -> QuotaKind.DATA
                else -> QuotaKind.VOICE
            }
            PackageQuotaBadge(txt, ico, kind)
        }

    val bonusTexts: List<String>
        get() = bonusData.mapNotNull { extractFlexibleText(it, "text", "value", "name").takeIf(String::isNotBlank) }

    val detailRows: List<PackageDetailRow>
        get() = packageDetails.mapNotNull { el ->
            runCatching {
                val obj = el.jsonObject
                val n = cleanHtmlSnippet(obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty())
                val v = cleanHtmlSnippet(obj["value"]?.jsonPrimitive?.contentOrNull.orEmpty())
                if (n.isNotBlank() || v.isNotBlank()) PackageDetailRow(n, v) else null
            }.getOrNull()
        }

    /**
     * Extracts human-readable app/scope summary from packageDetails so "Unlimited" plans
     * immediately show WHAT is unlimited right on the card (e.g., "Netflix", "YouTube, WhatsApp, FB, IG").
     */
    val scopeHighlight: String?
        get() {
            val ignoredNames = setOf("price", "validity", "anytime data", "anytime", "any net voice", "any net sms", "any net", "bonus data")
            val relevant = detailRows.filter { row ->
                val n = row.name.trim().lowercase()
                n.isNotBlank() && n !in ignoredNames && !n.startsWith("price") && !n.startsWith("validity")
            }
            if (relevant.isEmpty()) return null
            // Prefer rows that describe specific apps or unlimited targets
            val appRow = relevant.firstOrNull { r ->
                val l = r.name.lowercase()
                l.contains("youtube") || l.contains("whatsapp") || l.contains("facebook") ||
                    l.contains("netflix") || l.contains("instagram") || l.contains("tiktok") ||
                    l.contains("zoom") || l.contains("video") || l.contains("work") ||
                    l.contains("viber") || l.contains("imo") || r.value.equals("unlimited", ignoreCase = true)
            } ?: return null

            val cleanName = appRow.name
                .replace(Regex("^Unlimited\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\s*,\\s*"), ", ")
                .trim()
            return if (appRow.value.equals("unlimited", ignoreCase = true)) {
                "Unlimited for $cleanName"
            } else {
                "$cleanName: ${appRow.value}"
            }
        }

    /**
     * Extra perks found in packageDetails (like bonus Anytime Data or Any Net minutes on Social plans)
     * that aren't already listed in volume/voiceData chips.
     */
    val extraDetailBadges: List<PackageQuotaBadge>
        get() {
            val existingTexts = (volumeBadges.map { it.text } + voiceBadges.map { it.text } + bonusTexts)
                .map { it.lowercase().replace(" ", "") }
            return detailRows.mapNotNull { row ->
                val n = row.name.trim().lowercase()
                val v = row.value.trim()
                if (v.isBlank() || n.startsWith("price") || n.startsWith("validity")) return@mapNotNull null
                val normV = v.lowercase().replace(" ", "")
                if (existingTexts.any { it.contains(normV) || normV.contains(it) }) return@mapNotNull null
                when {
                    n.contains("anytime") && !n.contains("work") && !n.contains("video") ->
                        PackageQuotaBadge("$v Anytime", kind = QuotaKind.DATA)
                    n.contains("night") ->
                        PackageQuotaBadge("$v Night", kind = QuotaKind.BONUS)
                    (n.contains("any net") || n.contains("voice")) && v.lowercase().contains("min") ->
                        PackageQuotaBadge("$v Any Net", kind = QuotaKind.VOICE)
                    else -> null
                }
            }
        }

    val noteTexts: List<String>
        get() = noteData.mapNotNull { extractFlexibleText(it, "title", "desc", "note", "value").takeIf(String::isNotBlank) }.distinct()

    val numericPrice: Double
        get() {
            val raw = price?.contentOrNull.orEmpty()
            return Regex("[\\d,.]+").find(raw)?.value?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        }

    val formattedPrice: String
        get() {
            val detailPrice = detailRows.firstOrNull { it.name.equals("Price", ignoreCase = true) }
                ?.value?.trim()?.takeIf(String::isNotBlank)
            if (detailPrice != null) return detailPrice
            val raw = price?.contentOrNull?.trim().orEmpty()
            if (raw.isBlank()) return "—"
            val asNum = raw.toDoubleOrNull()
            return if (asNum != null) {
                val formatted = if (asNum % 1.0 == 0.0) {
                    NumberFormat.getIntegerInstance(Locale.US).format(asNum.toLong())
                } else {
                    String.format(Locale.US, "%,.2f", asNum)
                }
                if (taxIncluded) "Rs. $formatted + tax" else "Rs. $formatted"
            } else {
                if (raw.startsWith("Rs", ignoreCase = true)) raw else "Rs. $raw"
            }
        }
}

// ==================== Recommended Data Packages (/scapp/midendProxy/getQuickAddonAndReload) ====================

@Serializable
data class QuickAddonResponse(
    val success: Boolean = false,
    val type: String? = null,
    val config: QuickAddonConfig? = null
)

@Serializable
data class QuickAddonConfig(
    val header: String? = null,
    val dataList: List<RecommendedPackageItem> = emptyList()
)

@Serializable
data class RecommendedPackageItem(
    val packCode: String = "",
    val validity: String = "",
    val amount: String = "",
    val price: String = "",
    val packName: String? = null,
    val priceText: String? = null,
    val taxIncluded: Boolean = false,
    val packDetails: List<JsonElement> = emptyList(),
    val noteData: List<JsonElement>? = null
) {
    val displayName: String get() = packName?.trim()?.takeIf(String::isNotBlank) ?: "Data Pack"
    val displayPrice: String
        get() = priceText?.trim()?.takeIf(String::isNotBlank)
            ?: price.trim().takeIf(String::isNotBlank)?.let { "Rs. $it" }
            ?: "—"

    val detailRows: List<PackageDetailRow>
        get() = packDetails.mapNotNull { el ->
            runCatching {
                val obj = el.jsonObject
                val n = cleanHtmlSnippet(obj["name"]?.jsonPrimitive?.contentOrNull.orEmpty())
                val v = cleanHtmlSnippet(obj["value"]?.jsonPrimitive?.contentOrNull.orEmpty())
                if (n.isNotBlank() || v.isNotBlank()) PackageDetailRow(n, v) else null
            }.getOrNull()
        }

    val bonusBadge: String?
        get() = detailRows.firstOrNull { row ->
            val n = row.name.lowercase()
            n.contains("night") || n.contains("bonus")
        }?.let { "+${it.value} ${if (it.name.lowercase().contains("night")) "Night" else "Bonus"}" }

    val noteTexts: List<String>
        get() = noteData.orEmpty().mapNotNull {
            extractFlexibleText(it, "title", "desc", "note", "value").takeIf(String::isNotBlank)
        }.distinct()
}

data class PackageDetailRow(
    val name: String = "",
    val value: String = ""
)

private fun extractIconUrl(el: JsonElement?): String? {
    val obj = el as? JsonObject ?: return null
    val url = (obj["iconUrl"] as? JsonPrimitive)?.contentOrNull?.trim()
    return url?.takeIf { it.startsWith("http", ignoreCase = true) }
}

private fun isAppClusterIcon(url: String): Boolean {
    val lower = url.lowercase()
    return !lower.endsWith("daytime.png") &&
        !lower.endsWith("phone.png") &&
        !lower.endsWith("sms.png") &&
        !lower.endsWith("validity.png")
}

private fun extractFlexibleText(el: JsonElement?, vararg keys: String): String {
    if (el == null) return ""
    return when (el) {
        is JsonPrimitive -> cleanHtmlSnippet(el.contentOrNull.orEmpty())
        is JsonObject -> {
            for (k in keys) {
                val v = (el[k] as? JsonPrimitive)?.contentOrNull
                if (!v.isNullOrBlank()) return cleanHtmlSnippet(v)
            }
            ""
        }
        else -> ""
    }
}

private fun cleanHtmlSnippet(raw: String): String {
    return raw
        .replace(Regex("<[^>]+>"), " ")
        .replace("&amp;", "&")
        .replace("&nbsp;", " ")
        .replace(Regex("\\(\\s*\\)"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
}

fun enhanceOfferImageUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.contains("drive.google.com/thumbnail", ignoreCase = true) && !trimmed.contains("sz=")) {
        return if (trimmed.contains("?")) "$trimmed&sz=w1000" else "$trimmed?sz=w1000"
    }
    return trimmed
}

// ==================== Usage Report (/webapp/UsageHistory/BarChart & getPieChartInfo) ====================

@Serializable
data class UsageBarChartResponse(
    val success: Boolean = false,
    val data: JsonElement? = null
) {
    val parsedData: UsageBarChartData?
        get() {
            val obj = data as? JsonObject ?: return null
            val totalUsed = (obj["totalUsed"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val dataSetY = (obj["dataSetY"] as? kotlinx.serialization.json.JsonArray)?.toList().orEmpty()
            val chartArr = (obj["chartData"] as? kotlinx.serialization.json.JsonArray) ?: return UsageBarChartData(totalUsed, dataSetY, emptyList())
            val days = chartArr.mapNotNull { el ->
                val d = el as? JsonObject ?: return@mapNotNull null
                val progressList = (d["progressData"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { segEl ->
                    val sObj = segEl as? JsonObject ?: return@mapNotNull null
                    val prog = (sObj["usageProgress"] as? JsonPrimitive)?.contentOrNull?.toFloatOrNull() ?: 0f
                    val color = (sObj["packColorCode"] as? JsonPrimitive)?.contentOrNull
                    UsageProgressSegment(prog, color)
                }.orEmpty()
                UsageBarDayItem(
                    prograssId = (d["prograssId"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0,
                    date = (d["date"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    fullDate = (d["fullDate"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    total = (d["total"] as? JsonPrimitive)?.contentOrNull,
                    totalRaw = d["totalRaw"] as? JsonPrimitive,
                    progressData = progressList,
                    detailBrakeDown = d["detailBrakeDown"],
                    summary = d["summary"]
                )
            }
            return UsageBarChartData(totalUsed = totalUsed, dataSetY = dataSetY, chartData = days)
        }
}

@Serializable
data class UsageBarChartData(
    val totalUsed: String = "",
    val dataSetY: List<JsonElement> = emptyList(),
    val chartData: List<UsageBarDayItem> = emptyList()
)

@Serializable
data class UsageBarDayItem(
    val prograssId: Int = 0,
    val date: String = "",
    val fullDate: String = "",
    val total: String? = null,
    val totalRaw: JsonPrimitive? = null,
    val progressData: List<UsageProgressSegment> = emptyList(),
    val detailBrakeDown: JsonElement? = null,
    val summary: JsonElement? = null
) {
    val parsedSummary: UsageCallSmsSummary?
        get() {
            val obj = summary as? JsonObject ?: return null
            val itemCount = (obj["itemCount"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0
            val title = (obj["title"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val subTitle = (obj["subTitle"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val dateStr = (obj["date"] as? JsonPrimitive)?.contentOrNull.orEmpty()
            val items = (obj["list"] as? kotlinx.serialization.json.JsonArray)?.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                UsageCallSmsItem(
                    time = (o["time"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    number = (o["number"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    duration = (o["duration"] as? JsonPrimitive)?.contentOrNull.orEmpty(),
                    amount = (o["amount"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                )
            }.orEmpty()
            return UsageCallSmsSummary(itemCount, title, subTitle, dateStr, items)
        }

    val parsedBreakdown: UsageDataBreakdown?
        get() {
            val obj = detailBrakeDown as? JsonObject ?: return null
            val pkgObj = obj["packagesData"] as? JsonObject
            val pkgTotal = (pkgObj?.get("total") as? JsonPrimitive)?.contentOrNull.orEmpty()
            val pkgItems = (pkgObj?.get("details") as? kotlinx.serialization.json.JsonArray)
                ?.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    val n = (o["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    val v = (o["value"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    val c = (o["color"] as? JsonPrimitive)?.contentOrNull
                    if (n.isNotBlank()) UsageBreakdownEntry(n, v, c) else null
                }.orEmpty()
            val otherItems = (obj["otherData"] as? kotlinx.serialization.json.JsonArray)
                ?.mapNotNull { el ->
                    val o = el as? JsonObject ?: return@mapNotNull null
                    val n = (o["name"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    val v = (o["value"] as? JsonPrimitive)?.contentOrNull.orEmpty()
                    val c = (o["packColor"] as? JsonPrimitive)?.contentOrNull
                    if (n.isNotBlank()) UsageBreakdownEntry(n, v, c) else null
                }.orEmpty()
            return UsageDataBreakdown(pkgTotal, pkgItems, otherItems)
        }
}

data class UsageDataBreakdown(
    val packagesTotal: String,
    val packageDetails: List<UsageBreakdownEntry>,
    val otherCategories: List<UsageBreakdownEntry>
)

data class UsageBreakdownEntry(
    val name: String,
    val value: String,
    val colorHex: String? = null
)

@Serializable
data class UsageProgressSegment(
    val usageProgress: Float = 0f,
    val packColorCode: String? = null
)

@Serializable
data class UsageCallSmsSummary(
    val itemCount: Int = 0,
    val title: String = "",
    val subTitle: String = "",
    val date: String = "",
    val list: List<UsageCallSmsItem> = emptyList()
)

@Serializable
data class UsageCallSmsItem(
    val time: String = "",
    val number: String = "",
    val duration: String = "",
    val amount: String = ""
)

@Serializable
data class UsagePieChartResponse(
    val success: Boolean = false,
    val data: UsagePieChartData? = null
)

@Serializable
data class UsagePieChartData(
    val dateRange: String = "",
    @SerialName("Total") val total: String = "",
    val listData: List<UsagePieCategory> = emptyList()
)

@Serializable
data class UsagePieCategory(
    val categoryName: String = "",
    val categoryValue: String = "",
    val categoryItems: List<UsagePieAppItem> = emptyList()
)

@Serializable
data class UsagePieAppItem(
    val color: String? = null,
    val name: String = "",
    val data: String = "",
    @SerialName("precentage") val percentage: String = ""
)

// ==================== Account Transactions (/scapp/chargingHistory/getInfoTrans) ====================

@Serializable
data class TransactionsResponse(
    val success: Boolean = false,
    val types: List<TransactionFilterType> = emptyList(),
    val data: List<AccountTransactionItem> = emptyList()
)

@Serializable
data class TransactionFilterType(
    val text: String = "",
    val value: String = ""
)

@Serializable
data class AccountTransactionItem(
    val date: String = "",
    @SerialName("date_single") val dateSingle: String = "",
    @SerialName("time_single") val timeSingle: String = "",
    val info: String = "",
    val amount: String = "",
    @SerialName("amount_new") val amountNew: String = "",
    @SerialName("amount_type") val amountType: String = "",
    val type: String = ""
) {
    val isCredit: Boolean
        get() = amountType.equals("R", ignoreCase = true) ||
            amountType.equals("C", ignoreCase = true) ||
            amountNew.trim().startsWith("+")

    val numericAmount: Double
        get() {
            val raw = amountNew.ifBlank { amount }
            return Regex("[\\d,.]+").find(raw)?.value?.replace(",", "")?.toDoubleOrNull() ?: 0.0
        }

    val displayTitle: String
        get() {
            val trimmed = info.trim()
            if (trimmed.all(Char::isDigit) && trimmed.length in 9..11) {
                return formatNumber(trimmed)
            }
            if (trimmed.startsWith("OMOB0", ignoreCase = true)) {
                return if (type.isNotBlank()) "Online $type" else "Online Reload"
            }
            return trimmed.replace('_', ' ').ifBlank { type.ifBlank { "Transaction" } }
        }

    val displayAmount: String
        get() {
            val clean = amountNew.trim().replace("+", "").replace("-", "").trim()
            val num = clean.ifBlank { amount.replace("Rs", "", ignoreCase = true).replace("-", "").replace("+", "").trim() }
            return if (isCredit) "+ Rs. $num" else "- Rs. $num"
        }
}

// ==================== Saved Cards & Quick Pay (/scapp/ocp/* & /scapp/bill/getNumberDetails) ====================

@Serializable
data class ListCardsResponse(
    val success: Boolean = false,
    val data: ListCardsData? = null,
    val errormsg: String? = null,
    val error: String? = null,
    val message: String? = null
)

@Serializable
data class ListCardsData(
    val count: Int = 0,
    val cardList: List<SavedPaymentCard> = emptyList()
)

@Serializable
data class SavedPaymentCard(
    val cardId: Int = 0,
    val invId: String = "",
    @SerialName("card_id") val cardUuid: String = "",
    val cardCaption: String = "",
    val defaultCard: Boolean = false,
    val orderId: Int = 0,
    val activeStatus: String = "",
    val cardNumberMask: String = "",
    val cardNumber: String = "",
    val unformatMask: String = "",
    val cardType: String = "",
    val cardTypeActual: String = "",
    val expDate: String = "",
    val cardStatus: String = ""
) {
    val last4: String
        get() {
            val digits = cardNumberMask.ifBlank { cardNumber }.filter(Char::isDigit)
            return if (digits.length >= 4) digits.takeLast(4) else cardNumberMask.takeLast(4)
        }

    val maskedShort: String
        get() = "•••• $last4"

    val brandLabel: String
        get() = cardTypeActual.ifBlank { cardType }.ifBlank { "Card" }

    val isExpired: Boolean
        get() = cardStatus.equals("expired", ignoreCase = true)

    val isUsable: Boolean
        get() = invId.isNotBlank() && !cardStatus.equals("not_verified", ignoreCase = true)
}

@Serializable
data class NumberDetailsResponse(
    val success: Boolean = false,
    val data: NumberDetailsData? = null,
    val errormsg: String? = null,
    val error: String? = null,
    val message: String? = null,
    val info: String? = null,
    val msg: String? = null,
    val errorMessage: String? = null
) {
    val bestError: String?
        get() = listOfNotNull(errormsg, error, message, info, msg, errorMessage)
            .map { cleanHtmlSnippet(it) }
            .firstOrNull { it.isNotBlank() }
}

@Serializable
data class NumberDetailsData(
    val lob: String = "MOBILE",
    val connType: String = "PREPAID",
    val hybrid: Boolean = false
)

@Serializable
data class BulkPayItem(
    val accNo: String,
    val lob: String,
    val amount: Double,
    @SerialName("conn_type") val connTypeSnake: String,
    val connType: String,
    @SerialName("pay_for") val payFor: String,
    val otherNumber: String,
    val hybrid: Boolean,
    val isHybrid: Boolean
)

@Serializable
data class PayConfResponse(
    val success: Boolean = false,
    @SerialName("trn_id") val trnId: String = "",
    val url: String = "",
    @SerialName("api_trn_id") val apiTrnId: String = "",
    val errormsg: String? = null,
    val error: String? = null,
    val message: String? = null,
    val info: String? = null,
    val msg: String? = null,
    val errorMessage: String? = null
) {
    val bestError: String?
        get() = listOfNotNull(errormsg, error, message, info, msg, errorMessage)
            .map { cleanHtmlSnippet(it) }
            .firstOrNull { it.isNotBlank() }
}

@Serializable
data class DoPayResponse(
    val success: Boolean = false,
    @SerialName("open_validate_page") val openValidatePage: Boolean = false,
    val url: String? = null,
    @SerialName("trn_id") val trnId: String? = null,
    val title: String? = null,
    val errormsg: String? = null,
    val error: String? = null,
    val message: String? = null,
    val info: String? = null,
    val msg: String? = null,
    val errorMessage: String? = null
) {
    val bestError: String?
        get() = listOfNotNull(errormsg, info, message, errorMessage, msg, error, title)
            .map { cleanHtmlSnippet(it) }
            .firstOrNull { it.isNotBlank() }
}

@Serializable
data class CardPaymentStatusResponse(
    val success: Boolean = false,
    @SerialName("pay_status") val payStatus: String = "",
    val amount: String = "",
    @SerialName("trn_id") val trnId: JsonPrimitive? = null,
    val stsdata: List<PaymentStatusEntry> = emptyList(),
    val needVerification: Boolean = false,
    val paidMethod: String = "",
    val title: String? = null,
    val errormsg: String? = null,
    val error: String? = null,
    val message: String? = null,
    val info: String? = null,
    val msg: String? = null,
    val errorMessage: String? = null
) {
    val trnIdText: String
        get() = trnId?.contentOrNull.orEmpty()

    val bestError: String?
        get() = listOfNotNull(errormsg, info, message, errorMessage, msg, error, title)
            .map { cleanHtmlSnippet(it) }
            .firstOrNull { it.isNotBlank() }
}

@Serializable
data class PaymentStatusEntry(
    val amount: String = "",
    val accNo: String = "",
    val icon: String = ""
)

// ==================== Package, Recommended Pack & Offer Activation ====================

@Serializable
data class PackageActivateResponse(
    val success: Boolean = false,
    val title: String? = null,
    val info: String? = null,
    val message: String? = null,
    val errormsg: String? = null,
    val error: String? = null,
    val insufficient: Boolean = false,
    val creditExceed: Boolean = false,
    val packAmount: JsonPrimitive? = null,
    val errorCode: String? = null
) {
    val cleanTitle: String
        get() = cleanHtmlSnippet(title.orEmpty()).ifBlank {
            when {
                success -> "Activated!"
                insufficient -> "Insufficient balance"
                creditExceed -> "Credit limit exceeded"
                else -> "Activation failed"
            }
        }

    val cleanInfo: String
        get() = listOfNotNull(info, errormsg, message, error)
            .map { cleanHtmlSnippet(it) }
            .firstOrNull { it.isNotBlank() }
            .orEmpty()

    val numericPackAmount: Double
        get() = packAmount?.contentOrNull
            ?.replace(",", "")
            ?.let { Regex("[\\d.]+").find(it)?.value }
            ?.toDoubleOrNull()
            ?: 0.0
}

@Serializable
data class NboOfferDetailsResponse(
    val success: Boolean = false,
    val data: NboOfferDetailsData? = null
)

@Serializable
data class NboOfferDetailsData(
    val image: String = "",
    val title: String = "",
    val description: String = "",
    val terms: String = "",
    val value: JsonPrimitive? = null
) {
    val numericValue: Double
        get() = value?.contentOrNull?.replace(",", "")?.toDoubleOrNull() ?: 0.0
}

fun extractOfferPrice(offer: NboOffer): Double {
    val match = Regex("for\\s+Rs\\.?\\s*([\\d,.]+)", RegexOption.IGNORE_CASE).find(offer.title)
        ?: Regex("Rs\\.?\\s*([\\d,.]+)", RegexOption.IGNORE_CASE).find(offer.title)
    return match?.groupValues?.getOrNull(1)?.replace(",", "")?.toDoubleOrNull() ?: 0.0
}

fun formatNumber(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    val normalized = when {
        digits.startsWith("94") && digits.length == 11 -> "0" + digits.substring(2)
        digits.length == 9 -> "0$digits"
        else -> digits
    }
    return if (normalized.length == 10) {
        "${normalized.substring(0, 3)} ${normalized.substring(3, 6)} ${normalized.substring(6)}"
    } else {
        raw
    }
}

fun normalizeApiConn(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("94") && digits.length == 11 -> digits.substring(2)
        digits.startsWith("0") && digits.length == 10 -> digits.substring(1)
        else -> digits
    }
}
