package lk.dialog.m3e.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import java.io.File

@Serializable
data class GlobalMetaCache(
    val connections: List<ManagedConnection> = emptyList(),
    val unreadCount: Int = 0,
    val notificationGroups: List<NotificationDateGroup> = emptyList(),
    val savedAtMs: Long = 0L
)

@Serializable
data class ConnectionDashboardCache(
    val connRef: String = "",
    val connDetails: ConnDetailsData? = null,
    val usageInfo: UsageInfoData? = null,
    val dataDetails: List<DataDetailGroup> = emptyList(),
    val billData: BillData? = null,
    val offers: List<NboOffer> = emptyList(),
    val offersCountdownMs: Long = 0L,
    val banners: List<BannerItem> = emptyList(),
    val services: List<ServiceTileItem> = emptyList(),
    val recommendedPackages: List<RecommendedPackageItem> = emptyList(),
    val videoQualitySdActive: Boolean? = null,
    val savedAtMs: Long = 0L
)

@Serializable
data class PackageCatalogCache(
    val tabs: List<PackageTabGroup> = emptyList(),
    val savedAtMs: Long = 0L
)

@Serializable
data class UsageHistoryCache(
    val barChart: UsageBarChartData? = null,
    val savedAtMs: Long = 0L
)

@Serializable
data class TransactionsCache(
    val types: List<TransactionFilterType> = emptyList(),
    val items: List<AccountTransactionItem> = emptyList(),
    val savedAtMs: Long = 0L
)

@Serializable
data class SavedCardsCache(
    val cards: List<SavedPaymentCard> = emptyList(),
    val savedAtMs: Long = 0L
)

class DialogCache(private val context: Context) {
    private val cacheDir: File by lazy {
        File(context.filesDir, "dialog_cache_v1").apply { mkdirs() }
    }

    private val json = DialogNetwork.cacheJson

    private fun safeKey(raw: String): String =
        raw.filter { it.isLetterOrDigit() || it == '_' || it == '-' }.ifBlank { "default" }

    private fun writeAtomic(file: File, content: String) {
        runCatching {
            file.parentFile?.mkdirs()
            val tmp = File(file.parentFile, "${file.name}.tmp")
            tmp.writeText(content, Charsets.UTF_8)
            if (!tmp.renameTo(file)) {
                file.writeText(content, Charsets.UTF_8)
                tmp.delete()
            }
        }
    }

    fun loadGlobalMeta(): GlobalMetaCache? = runCatching {
        val f = File(cacheDir, "global_meta.json")
        if (!f.exists()) return null
        json.decodeFromString<GlobalMetaCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun saveGlobalMeta(meta: GlobalMetaCache) {
        runCatching {
            writeAtomic(File(cacheDir, "global_meta.json"), json.encodeToString(meta))
        }
    }

    fun loadDashboard(connRef: String): ConnectionDashboardCache? = runCatching {
        val f = File(cacheDir, "dash_${safeKey(connRef)}.json")
        if (!f.exists()) return null
        json.decodeFromString<ConnectionDashboardCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun saveDashboard(snapshot: ConnectionDashboardCache) {
        if (snapshot.connRef.isBlank()) return
        runCatching {
            writeAtomic(
                File(cacheDir, "dash_${safeKey(snapshot.connRef)}.json"),
                json.encodeToString(snapshot)
            )
        }
    }

    fun loadPackages(connRef: String, kind: PackageCatalogKind): PackageCatalogCache? = runCatching {
        val f = File(cacheDir, "pkg2_${safeKey(connRef)}_${kind.name.lowercase()}.json")
        if (!f.exists()) return null
        json.decodeFromString<PackageCatalogCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun savePackages(connRef: String, kind: PackageCatalogKind, tabs: List<PackageTabGroup>) {
        if (connRef.isBlank() || tabs.isEmpty()) return
        runCatching {
            val payload = PackageCatalogCache(tabs = tabs, savedAtMs = System.currentTimeMillis())
            writeAtomic(
                File(cacheDir, "pkg2_${safeKey(connRef)}_${kind.name.lowercase()}.json"),
                json.encodeToString(payload)
            )
        }
    }

    fun loadUsageHistory(connRef: String, usageType: String, rangeType: String): UsageHistoryCache? = runCatching {
        val f = File(cacheDir, "usage_${safeKey(connRef)}_${safeKey(usageType)}_${safeKey(rangeType)}.json")
        if (!f.exists()) return null
        json.decodeFromString<UsageHistoryCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun saveUsageHistory(connRef: String, usageType: String, rangeType: String, data: UsageBarChartData) {
        if (connRef.isBlank()) return
        runCatching {
            writeAtomic(
                File(cacheDir, "usage_${safeKey(connRef)}_${safeKey(usageType)}_${safeKey(rangeType)}.json"),
                json.encodeToString(UsageHistoryCache(barChart = data, savedAtMs = System.currentTimeMillis()))
            )
        }
    }

    fun loadTransactions(connRef: String, filterType: String): TransactionsCache? = runCatching {
        val f = File(cacheDir, "tx_${safeKey(connRef)}_${safeKey(filterType)}.json")
        if (!f.exists()) return null
        json.decodeFromString<TransactionsCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun saveTransactions(connRef: String, filterType: String, types: List<TransactionFilterType>, items: List<AccountTransactionItem>) {
        if (connRef.isBlank()) return
        runCatching {
            writeAtomic(
                File(cacheDir, "tx_${safeKey(connRef)}_${safeKey(filterType)}.json"),
                json.encodeToString(TransactionsCache(types = types, items = items, savedAtMs = System.currentTimeMillis()))
            )
        }
    }

    fun loadSavedCards(): SavedCardsCache? = runCatching {
        val f = File(cacheDir, "saved_cards.json")
        if (!f.exists()) return null
        json.decodeFromString<SavedCardsCache>(f.readText(Charsets.UTF_8))
    }.getOrNull()

    fun saveSavedCards(cards: List<SavedPaymentCard>) {
        runCatching {
            writeAtomic(
                File(cacheDir, "saved_cards.json"),
                json.encodeToString(SavedCardsCache(cards = cards, savedAtMs = System.currentTimeMillis()))
            )
        }
    }

    fun clearAll() {
        runCatching {
            cacheDir.listFiles()?.forEach { it.delete() }
            File(context.cacheDir, "coil_image_cache").deleteRecursively()
        }
    }

    fun computeTotalCacheBytes(): Long {
        var total = 0L
        runCatching {
            cacheDir.walkTopDown().filter { it.isFile }.forEach { total += it.length() }
            val imgDir = File(context.cacheDir, "coil_image_cache")
            if (imgDir.exists()) {
                imgDir.walkTopDown().filter { it.isFile }.forEach { total += it.length() }
            }
        }
        return total
    }
}
