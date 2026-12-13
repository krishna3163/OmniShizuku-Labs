package moe.shizuku.plugin.wallyou

import net.youapps.wallpaper_apis.Wallpaper

enum class WallpaperOrientationFilter(val label: String) {
    ANY("Any"),
    PORTRAIT("Portrait"),
    LANDSCAPE("Landscape"),
    SQUARE("Square")
}

enum class WallpaperMinimumResolution(val label: String, val minimumPixels: Long) {
    ANY("Any", 0L),
    HD("HD", 1280L * 720L),
    FULL_HD("Full HD", 1920L * 1080L),
    QHD("QHD", 2560L * 1440L),
    UHD("4K", 3840L * 2160L)
}

/**
 * Metadata-only local filters. Providers that omit resolution remain visible under
 * the default filters; explicit resolution/orientation filters require known metadata.
 */
internal object WallYouWallpaperFilters {
    private val resolutionPattern = Regex("""(\\d{2,5})\\s*[x×]\\s*(\\d{2,5})""", RegexOption.IGNORE_CASE)

    data class Dimensions(val width: Int, val height: Int) {
        init {
            require(width > 0 && height > 0)
        }
        val pixels: Long get() = width.toLong() * height.toLong()
        val orientation: WallpaperOrientationFilter
            get() = when {
                width > height -> WallpaperOrientationFilter.LANDSCAPE
                height > width -> WallpaperOrientationFilter.PORTRAIT
                else -> WallpaperOrientationFilter.SQUARE
            }
    }

    fun parseResolution(value: String?): Dimensions? {
        if (value.isNullOrBlank() || value.length > 32) return null
        val match = resolutionPattern.find(value) ?: return null
        val width = match.groupValues[1].toIntOrNull() ?: return null
        val height = match.groupValues[2].toIntOrNull() ?: return null
        if (width !in 1..20_000 || height !in 1..20_000) return null
        return runCatching { Dimensions(width, height) }.getOrNull()
    }

    fun matches(
        wallpaper: Wallpaper,
        orientation: WallpaperOrientationFilter,
        minimumResolution: WallpaperMinimumResolution
    ): Boolean {
        if (orientation == WallpaperOrientationFilter.ANY && minimumResolution == WallpaperMinimumResolution.ANY) {
            return true
        }
        val dimensions = parseResolution(wallpaper.resolution) ?: return false
        if (orientation != WallpaperOrientationFilter.ANY && dimensions.orientation != orientation) return false
        if (minimumResolution != WallpaperMinimumResolution.ANY &&
            dimensions.pixels < minimumResolution.minimumPixels
        ) return false
        return true
    }

    fun filter(
        wallpapers: List<Wallpaper>,
        orientation: WallpaperOrientationFilter,
        minimumResolution: WallpaperMinimumResolution
    ): List<Wallpaper> = wallpapers.filter { matches(it, orientation, minimumResolution) }
}
