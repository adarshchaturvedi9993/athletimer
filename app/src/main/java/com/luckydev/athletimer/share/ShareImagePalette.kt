package com.luckydev.athletimer.share

import android.graphics.Color
import androidx.annotation.ColorInt

/**
 * Centralized color palette for all rendered highlight/stats share images and Story exports.
 * Keeps fixed visual branding for exported PNG cards & transparent stickers in one place.
 */
internal object ShareImagePalette {

    // Core Brand & Gallery Template Colors
    @ColorInt val BrandCrimson = Color.parseColor("#D93848")
    @ColorInt val BrandBurgundy = Color.parseColor("#7D1628")
    @ColorInt val BrandBurgundyDark = Color.parseColor("#14070B")
    @ColorInt val BrandBurgundyMid = Color.parseColor("#240B14")
    @ColorInt val BrandBurgundyGlass = Color.parseColor("#B814070B")
    @ColorInt val BrandRose = Color.parseColor("#E85C75")
    @ColorInt val BrandChampagne = Color.parseColor("#F3E5CF")
    @ColorInt val BrandChampagneMuted = Color.parseColor("#D8C3B0")
    @ColorInt val BrandGreen = Color.parseColor("#22C55E")
    @ColorInt val ShadowDark = Color.parseColor("#B5000000")
    @ColorInt val DotRoseAlpha = Color.parseColor("#A6E85C75")

    // Instagram Story Sticker Background Gradient Extras
    const val IG_STORY_TOP_BG_HEX = "#15070B"
    const val IG_STORY_BOTTOM_BG_HEX = "#2C0B16"

    // Map Backdrop & Route Rendering Colors
    @ColorInt val MapDarkBg = Color.parseColor("#131A24")
    @ColorInt val MapDarkBgEnd = Color.parseColor("#1A2332")
    @ColorInt val MapLightBg = Color.parseColor("#EFECE6")
    @ColorInt val MapLightPark = Color.parseColor("#DDEBD2")
    @ColorInt val MapLightMinorRoad = Color.parseColor("#F9F7F3")
    val MapDarkBlockColors: List<Int> = listOf(
        Color.parseColor("#1B2D2A"),
        Color.parseColor("#192230"),
        Color.parseColor("#161E2B"),
        Color.parseColor("#1E2838")
    )
    @ColorInt val MapDarkMinorRoad = Color.parseColor("#253142")
    @ColorInt val MapDarkMajorRoad = Color.parseColor("#35455C")
    @ColorInt val MapRouteCasingDark = Color.parseColor("#D814070B")
    @ColorInt val MapRouteCasingLight = Color.parseColor("#F5FFFFFF")
    @ColorInt val AttributionText = Color.parseColor("#F5FFFFFF")
    @ColorInt val AttributionPillBg = Color.parseColor("#B50D0A0C")

    // Map Poster Gradients & Pills
    @ColorInt val PosterHazeMid = Color.parseColor("#99240B14")
    @ColorInt val PosterHazeDeep = Color.parseColor("#EB14070B")
    @ColorInt val PosterHazeSolid = Color.parseColor("#FA14070B")
    @ColorInt val PosterInsetMistMid = Color.parseColor("#BA240B14")
    @ColorInt val PosterInsetMistSolid = Color.parseColor("#F514070B")
    @ColorInt val PosterPillMutedBg = Color.parseColor("#407D1628")
    @ColorInt val PosterVignetteTop = Color.parseColor("#8814070B")
    @ColorInt val PosterFogMid = Color.parseColor("#B8240B14")

    // Overlay Shadows, Badges & Scrims
    @ColorInt val ShadowTextSticker = Color.parseColor("#B0000000")
    @ColorInt val ShadowTextStrong = Color.parseColor("#C0000000")
    @ColorInt val RouteCasingDark = Color.parseColor("#B8000000")
    @ColorInt val CoordPillBg = Color.parseColor("#AA0D0A0C")
    @ColorInt val PinLetterDark = Color.parseColor("#0B0B0E")
    @ColorInt val ElevStripStickerBg = Color.parseColor("#880D070A")
    @ColorInt val FooterStickerBg = Color.parseColor("#AA12060B")
    @ColorInt val PbBadgeText = Color.parseColor("#1B0F02")
    @ColorInt val PbBadgeGradStart = Color.parseColor("#FDE047")
    @ColorInt val PbBadgeGradEnd = Color.parseColor("#F59E0B")
    @ColorInt val HealthLiveText = Color.parseColor("#34D399")
    @ColorInt val HealthLiveBg = Color.parseColor("#2A34D399")

    // Theme: Satellite Crimson
    @ColorInt val SatCrimsonBgTop = Color.parseColor("#13070B")
    @ColorInt val SatCrimsonBgBottom = Color.parseColor("#1F0A11")
    @ColorInt val SatCrimsonSurface = Color.parseColor("#D91D0B12")
    @ColorInt val SatCrimsonSurfaceBorder = Color.parseColor("#66FB7185")
    @ColorInt val SatCrimsonPrimaryText = Color.parseColor("#FFF8F4")
    @ColorInt val SatCrimsonSecondaryText = Color.parseColor("#E6C6CE")
    @ColorInt val SatCrimsonAccent = Color.parseColor("#FB7185")
    @ColorInt val SatCrimsonAccentSecondary = Color.parseColor("#FDA4AF")
    @ColorInt val SatCrimsonRouteGlow = Color.parseColor("#88F43F5E")
    @ColorInt val SatCrimsonRouteStart = Color.parseColor("#34D399")
    @ColorInt val SatCrimsonRouteEnd = Color.parseColor("#FBBF24")
    @ColorInt val SatCrimsonMapBg = Color.parseColor("#120A0E")
    @ColorInt val SatCrimsonMapGrid = Color.parseColor("#2E4A2531")
    @ColorInt val SatCrimsonMapVignette = Color.parseColor("#CC13070B")
    @ColorInt val SatCrimsonBadgeText = Color.parseColor("#140408")
    @ColorInt val SatCrimsonRingDistance = Color.parseColor("#38BDF8")

    // Theme: Drone Mono
    @ColorInt val DroneBgTop = Color.parseColor("#0B0B0E")
    @ColorInt val DroneBgBottom = Color.parseColor("#15151A")
    @ColorInt val DroneSurface = Color.parseColor("#DC15151A")
    @ColorInt val DroneSurfaceBorder = Color.parseColor("#4DFFFFFF")
    @ColorInt val DronePrimaryText = Color.parseColor("#FAFAFA")
    @ColorInt val DroneSecondaryText = Color.parseColor("#B8B8C2")
    @ColorInt val DroneAccent = Color.parseColor("#FFFFFF")
    @ColorInt val DroneAccentSecondary = Color.parseColor("#F43F5E")
    @ColorInt val DroneRouteGlow = Color.parseColor("#80FFFFFF")
    @ColorInt val DroneRouteStart = Color.parseColor("#34D399")
    @ColorInt val DroneRouteEnd = Color.parseColor("#FB7185")
    @ColorInt val DroneMapBg = Color.parseColor("#101014")
    @ColorInt val DroneMapGrid = Color.parseColor("#2AFFFFFF")
    @ColorInt val DroneMapVignette = Color.parseColor("#C80B0B0E")
    @ColorInt val DroneBadgeText = Color.parseColor("#09090B")
    @ColorInt val DroneRingDistance = Color.parseColor("#38BDF8")

    // Theme: Editorial Cream
    @ColorInt val EditorialBgTop = Color.parseColor("#FBF8F3")
    @ColorInt val EditorialBgBottom = Color.parseColor("#F1E9DD")
    @ColorInt val EditorialSurface = Color.parseColor("#F5FFFFFF")
    @ColorInt val EditorialSurfaceBorder = Color.parseColor("#447A162E")
    @ColorInt val EditorialPrimaryText = Color.parseColor("#2D0A14")
    @ColorInt val EditorialSecondaryText = Color.parseColor("#6E4B55")
    @ColorInt val EditorialAccent = Color.parseColor("#881337")
    @ColorInt val EditorialAccentSecondary = Color.parseColor("#BE123C")
    @ColorInt val EditorialRouteGlow = Color.parseColor("#66BE123C")
    @ColorInt val EditorialRouteStart = Color.parseColor("#059669")
    @ColorInt val EditorialRouteEnd = Color.parseColor("#E11D48")
    @ColorInt val EditorialMapBg = Color.parseColor("#EDE4D6")
    @ColorInt val EditorialMapGrid = Color.parseColor("#247A162E")
    @ColorInt val EditorialMapVignette = Color.parseColor("#482D0A14")
    @ColorInt val EditorialBadgeText = Color.parseColor("#FFF8F4")
    @ColorInt val EditorialRingDistance = Color.parseColor("#0284C7")
    @ColorInt val EditorialRingCalories = Color.parseColor("#D97706")

    // Theme: Transparent Sticker
    @ColorInt val StickerSurface = Color.parseColor("#9E12060B")
    @ColorInt val StickerSurfaceBorder = Color.parseColor("#66FFFFFF")
    @ColorInt val StickerPrimaryText = Color.parseColor("#FFFFFF")
    @ColorInt val StickerSecondaryText = Color.parseColor("#FFE4E8")
    @ColorInt val StickerAccent = Color.parseColor("#FB7185")
    @ColorInt val StickerAccentSecondary = Color.parseColor("#FBBF24")
    @ColorInt val StickerRouteGlow = Color.parseColor("#B3FB7185")
    @ColorInt val StickerRouteStart = Color.parseColor("#34D399")
    @ColorInt val StickerBadgeText = Color.parseColor("#140408")
    @ColorInt val StickerRingDistance = Color.parseColor("#38BDF8")
}
