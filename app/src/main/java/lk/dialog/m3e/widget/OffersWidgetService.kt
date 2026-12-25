package lk.dialog.m3e.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import lk.dialog.m3e.R
import lk.dialog.m3e.data.NboOffer
import java.util.Locale

class OffersWidgetService : RemoteViewsService() {
    override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
        val appWidgetId = intent.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID
        )
        return OffersRemoteViewsFactory(applicationContext, appWidgetId)
    }
}

private class OffersRemoteViewsFactory(
    private val context: Context,
    private val appWidgetId: Int
) : RemoteViewsService.RemoteViewsFactory {

    private var connRef: String = ""
    private var offers: List<NboOffer> = emptyList()

    override fun onCreate() {
        loadData()
    }

    override fun onDataSetChanged() {
        loadData()
    }

    private fun loadData() {
        val snap = WidgetDataHelper.loadSnapshot(context, appWidgetId)
        connRef = snap.connRef
        offers = snap.offers
    }

    override fun onDestroy() {
        offers = emptyList()
    }

    override fun getCount(): Int = offers.size

    override fun getViewAt(position: Int): RemoteViews {
        val rv = RemoteViews(context.packageName, R.layout.widget_offer_item)
        val offer = offers.getOrNull(position) ?: return rv

        val parsed = parseOfferForWidget(offer.title)
        rv.setTextViewText(R.id.tv_offer_tag, parsed.tag)
        val combinedHeadline = if (parsed.days != null && !parsed.headline.contains("day", ignoreCase = true)) {
            "${parsed.headline} · ${parsed.days}"
        } else {
            parsed.headline
        }
        rv.setTextViewText(R.id.tv_offer_headline, combinedHeadline)
        rv.setTextViewText(R.id.tv_offer_price, parsed.price ?: "View")

        val fillIn = Intent().apply {
            putExtra(DialogWidgetActions.EXTRA_CONN_REF, connRef)
            putExtra(DialogWidgetActions.EXTRA_LAUNCH_ACTION, DialogWidgetActions.LAUNCH_OFFERS)
            putExtra(DialogWidgetActions.EXTRA_OFFER_ID, offer.offerId)
        }
        rv.setOnClickFillInIntent(R.id.offer_item_root, fillIn)
        return rv
    }

    override fun getLoadingView(): RemoteViews? = null
    override fun getViewTypeCount(): Int = 1
    override fun getItemId(position: Int): Long = offers.getOrNull(position)?.offerId?.hashCode()?.toLong() ?: position.toLong()
    override fun hasStableIds(): Boolean = true

    private data class ParsedWidgetOffer(
        val tag: String,
        val days: String?,
        val headline: String,
        val price: String?
    )

    private fun parseOfferForWidget(rawTitle: String): ParsedWidgetOffer {
        val title = rawTitle.trim()
        val saveMatch = Regex("SAVE\\s+Rs\\.?\\s*[\\d,.]+!?", RegexOption.IGNORE_CASE).find(title)
        val tag = saveMatch?.value?.uppercase(Locale.US) ?: "FLASH OFFER"

        val daysMatch = Regex("\\d+\\s+days?", RegexOption.IGNORE_CASE).find(title)
        val days = daysMatch?.value

        // Extract offer price (prefer "for Rs. X" over "SAVE Rs. Y")
        val forPriceMatch = Regex("for\\s+Rs\\.?\\s*([\\d,.]+)", RegexOption.IGNORE_CASE).find(title)
        val priceNum = forPriceMatch?.groupValues?.get(1)
            ?: Regex("Rs\\.?\\s*([\\d,.]+)", RegexOption.IGNORE_CASE).findAll(title).lastOrNull()?.groupValues?.get(1)
        val price = priceNum?.let { "Rs. $it" }

        // Clean concise headline (strip redundant "SAVE Rs. X!" prefix and "for Rs. Y for Z days" suffix if captured)
        var cleaned = title
        if (saveMatch != null) {
            cleaned = cleaned.replace(saveMatch.value, "").trim()
        }
        if (priceNum != null) {
            cleaned = cleaned.replace(Regex("\\s*for\\s+Rs\\.?\\s*" + Regex.escape(priceNum), RegexOption.IGNORE_CASE), "")
        }
        if (days != null) {
            cleaned = cleaned.replace(Regex("\\s*for\\s+" + Regex.escape(days), RegexOption.IGNORE_CASE), "")
        }
        cleaned = cleaned
            .replace(Regex("^Get\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim(' ', '-', '·', '!')
        val finalHeadline = if (cleaned.length >= 3) cleaned else title

        return ParsedWidgetOffer(
            tag = tag,
            days = days,
            headline = finalHeadline,
            price = price
        )
    }
}
