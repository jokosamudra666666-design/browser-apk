package com.madify.browser

import android.graphics.Color

data class MadifyTheme(
    val id: String,
    val name: String,
    val background: Int,
    val surface: Int,
    val accent: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val isDark: Boolean
)

object ThemeManager {
    val themes: List<MadifyTheme> = listOf(
        MadifyTheme("lava", "Kawah Lava", Color.parseColor("#141115"), Color.parseColor("#211B22"), Color.parseColor("#FF5722"), Color.WHITE, Color.parseColor("#B8AEB9"), true),
        MadifyTheme("amoled", "AMOLED Hitam", Color.parseColor("#000000"), Color.parseColor("#121212"), Color.parseColor("#FF6D00"), Color.WHITE, Color.parseColor("#9E9E9E"), true),
        MadifyTheme("ocean", "Samudra", Color.parseColor("#0E1726"), Color.parseColor("#17253B"), Color.parseColor("#38BDF8"), Color.WHITE, Color.parseColor("#94A3B8"), true),
        MadifyTheme("forest", "Rimba", Color.parseColor("#0F1A14"), Color.parseColor("#182920"), Color.parseColor("#34D399"), Color.WHITE, Color.parseColor("#9CA3AF"), true),
        MadifyTheme("sakura", "Sakura", Color.parseColor("#1D1318"), Color.parseColor("#2B1C24"), Color.parseColor("#F472B6"), Color.WHITE, Color.parseColor("#C4A7B6"), true),
        MadifyTheme("amber", "Bara Senja", Color.parseColor("#1A140E"), Color.parseColor("#282017"), Color.parseColor("#FBBF24"), Color.WHITE, Color.parseColor("#BFB3A3"), true),
        MadifyTheme("violet", "Nebula", Color.parseColor("#151121"), Color.parseColor("#211B33"), Color.parseColor("#A78BFA"), Color.WHITE, Color.parseColor("#B0A8C8"), true),
        MadifyTheme("crimson", "Merah Saga", Color.parseColor("#1B1012"), Color.parseColor("#29181B"), Color.parseColor("#FB7185"), Color.WHITE, Color.parseColor("#C2A3A8"), true),
        MadifyTheme("slate", "Abu Batu", Color.parseColor("#181A1F"), Color.parseColor("#24272E"), Color.parseColor("#60A5FA"), Color.WHITE, Color.parseColor("#9CA3AF"), true),
        MadifyTheme("mint_light", "Daun Muda", Color.parseColor("#F3F8F5"), Color.parseColor("#E3EFE8"), Color.parseColor("#059669"), Color.parseColor("#111827"), Color.parseColor("#4B5563"), false),
        MadifyTheme("sand_light", "Pasir Lembut", Color.parseColor("#FAF6F0"), Color.parseColor("#EFE7DA"), Color.parseColor("#D97706"), Color.parseColor("#1F2937"), Color.parseColor("#6B7280"), false),
        MadifyTheme("sky_light", "Langit Pagi", Color.parseColor("#F2F7FC"), Color.parseColor("#E2ECF7"), Color.parseColor("#2563EB"), Color.parseColor("#0F172A"), Color.parseColor("#475569"), false)
    )

    var currentIndex: Int = 0
        private set

    fun current(): MadifyTheme = themes[currentIndex]

    fun next(): MadifyTheme {
        currentIndex = (currentIndex + 1) % themes.size
        return current()
    }

    fun select(index: Int): MadifyTheme {
        if (index in themes.indices) currentIndex = index
        return current()
    }
}
