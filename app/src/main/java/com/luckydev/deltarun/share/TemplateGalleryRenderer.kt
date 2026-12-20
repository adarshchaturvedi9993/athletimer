package com.luckydev.deltarun.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import com.luckydev.deltarun.R

internal object TemplateGalleryRenderer {

    fun renderTemplate(
        context: Context,
        data: HighlightShareData,
        config: HighlightShareConfig,
        style: HighlightTemplateStyle,
        mapSnapshots: RouteMapSnapshots = RouteMapSnapshots(),
        scaleFactor: Float = 1f
    ): Bitmap {
        val ratio = config.aspectRatio
        val width = (ratio.widthPx * scaleFactor).toInt().coerceAtLeast(240)
        val height = kotlin.math.round(width / ratio.ratio).toInt().coerceAtLeast(240)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val displayFont = Typeface.create(
            TemplateDrawingUtils.loadFontSafe(context, R.font.sora, Typeface.DEFAULT_BOLD),
            Typeface.BOLD
        )
        val bodyFont = TemplateDrawingUtils.loadFontSafe(context, R.font.roboto_condensed, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val s = width / 1080f
        val metrics = TemplateDrawingUtils.formatMetrics(context, data, config)

        if (style.isTransparent) {
            canvas.drawColor(Color.TRANSPARENT)
        }

        when (style) {
            HighlightTemplateStyle.LIGHT_MAP_POSTER -> MapPosterTemplates.drawLightMapPoster(
                context, canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.DARK_FRAME_INSET_MAP -> MapPosterTemplates.drawDarkFrameInsetMap(
                context, canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.SATELLITE_FLYOVER_POSTER -> MapPosterTemplates.drawMapFlyoverPoster(
                context, canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LIGHT_MAP_MINIMAL_REPLAY -> MapPosterTemplates.drawLightMapMinimalReplay(
                context, canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_3COL -> StickerBadgeTemplates.drawStickerHud3Col(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_6COL -> StickerBadgeTemplates.drawStickerHud6Col(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.START_TIME_PILL -> StickerBadgeTemplates.drawStartTimePill(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LOCATION_BADGE -> StickerBadgeTemplates.drawLocationBadge(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STAMP_TICKET -> StickerBadgeTemplates.drawStampTicket(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_ROUTE_EDGE -> RouteReceiptTemplates.drawVerticalRouteEdge(
                context, canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = true
            )
            HighlightTemplateStyle.VERTICAL_EDGE_CLEAN -> RouteReceiptTemplates.drawVerticalRouteEdge(
                context, canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = false
            )
            HighlightTemplateStyle.ROUTE_DOTTED_RECEIPT -> RouteReceiptTemplates.drawRouteDottedReceipt(
                context, canvas, width, height, data, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.RECEIPT_CLEAN -> RouteReceiptTemplates.drawReceiptClean(
                context, canvas, width, height, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CENTER_STACK_OVER_ROUTE -> RouteReceiptTemplates.drawCenterStackOverRoute(
                context, canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.ROUTE_TRIO_SHOE -> RouteReceiptTemplates.drawRouteTrioChronograph(
                context, canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.MINIMAL_ROUTE_MARK -> RouteReceiptTemplates.drawMinimalRouteMark(
                context, canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_STACK_PURE -> MetricEditorialTemplates.drawVerticalStackPure(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CAPSULE_CLUSTER -> MetricEditorialTemplates.drawCapsuleCluster(
                context, canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.KM_SPLITS_BARS -> MetricEditorialTemplates.drawKmSplitsBars(
                context, canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.HERO_TRIO_MINI_ROUTE -> MetricEditorialTemplates.drawHeroTrioMiniRoute(
                context, canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
        }

        return bitmap
    }
}
