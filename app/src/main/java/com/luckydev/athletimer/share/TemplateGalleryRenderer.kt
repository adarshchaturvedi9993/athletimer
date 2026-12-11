package com.luckydev.athletimer.share

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Typeface
import com.luckydev.athletimer.R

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

        val displayFont = TemplateDrawingUtils.loadFontSafe(context, R.font.bebas_neue, Typeface.DEFAULT_BOLD)
        val bodyFont = TemplateDrawingUtils.loadFontSafe(context, R.font.inter, Typeface.DEFAULT)
        val bodyBoldFont = Typeface.create(bodyFont, Typeface.BOLD)
        val s = width / 1080f
        val metrics = TemplateDrawingUtils.formatMetrics(data, config)

        if (style.isTransparent) {
            canvas.drawColor(Color.TRANSPARENT)
        }

        when (style) {
            HighlightTemplateStyle.LIGHT_MAP_POSTER -> MapPosterTemplates.drawLightMapPoster(
                canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.DARK_FRAME_INSET_MAP -> MapPosterTemplates.drawDarkFrameInsetMap(
                canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.SATELLITE_FLYOVER_POSTER -> MapPosterTemplates.drawMapFlyoverPoster(
                canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LIGHT_MAP_MINIMAL_REPLAY -> MapPosterTemplates.drawLightMapMinimalReplay(
                canvas, width, height, data, metrics, config, mapSnapshots, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_3COL -> StickerBadgeTemplates.drawStickerHud3Col(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STICKER_HUD_6COL -> StickerBadgeTemplates.drawStickerHud6Col(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.START_TIME_PILL -> StickerBadgeTemplates.drawStartTimePill(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.LOCATION_BADGE -> StickerBadgeTemplates.drawLocationBadge(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.STAMP_TICKET -> StickerBadgeTemplates.drawStampTicket(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_ROUTE_EDGE -> RouteReceiptTemplates.drawVerticalRouteEdge(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = true
            )
            HighlightTemplateStyle.VERTICAL_EDGE_CLEAN -> RouteReceiptTemplates.drawVerticalRouteEdge(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s, drawRoute = false
            )
            HighlightTemplateStyle.ROUTE_DOTTED_RECEIPT -> RouteReceiptTemplates.drawRouteDottedReceipt(
                canvas, width, height, data, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.RECEIPT_CLEAN -> RouteReceiptTemplates.drawReceiptClean(
                canvas, width, height, metrics, config, displayFont, bodyFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CENTER_STACK_OVER_ROUTE -> RouteReceiptTemplates.drawCenterStackOverRoute(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.ROUTE_TRIO_SHOE -> RouteReceiptTemplates.drawRouteTrioChronograph(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.MINIMAL_ROUTE_MARK -> RouteReceiptTemplates.drawMinimalRouteMark(
                canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.VERTICAL_STACK_PURE -> MetricEditorialTemplates.drawVerticalStackPure(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.CAPSULE_CLUSTER -> MetricEditorialTemplates.drawCapsuleCluster(
                canvas, width, height, metrics, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.KM_SPLITS_BARS -> MetricEditorialTemplates.drawKmSplitsBars(
                canvas, width, height, data, config, displayFont, bodyBoldFont, s
            )
            HighlightTemplateStyle.HERO_TRIO_MINI_ROUTE -> MetricEditorialTemplates.drawHeroTrioMiniRoute(
                canvas, width, height, data, metrics, config, displayFont, bodyBoldFont, s
            )
        }

        return bitmap
    }
}
