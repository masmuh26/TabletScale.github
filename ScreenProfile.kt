package com.tabletscale.app.model

data class ScreenProfile(
    val id: String,
    val name: String,
    val subtitle: String,
    val smallestWidthDp: Int,
    val isDefault: Boolean = false
)

object PresetProfiles {
    val ALL = listOf(
        ScreenProfile(
            id = "phone",
            name = "HP Asli",
            subtitle = "Reset ukuran & DPI bawaan",
            smallestWidthDp = 0,
            isDefault = true
        ),
        ScreenProfile(
            id = "tab_7",
            name = "Tablet Mini 7\"",
            subtitle = "Cocok untuk layar HP kompak (600 dp)",
            smallestWidthDp = 600
        ),
        ScreenProfile(
            id = "tab_8",
            name = "Tablet 8\"",
            subtitle = "Mode 2 kolom seimbang (680 dp)",
            smallestWidthDp = 680
        ),
        ScreenProfile(
            id = "tab_10",
            name = "Tablet Lebar 10\"",
            subtitle = "Tampilan tablet penuh & tab (800 dp)",
            smallestWidthDp = 800
        ),
        ScreenProfile(
            id = "tab_12",
            name = "Desktop / Pro 12\"",
            subtitle = "Ruang kerja ekstra luas (960 dp)",
            smallestWidthDp = 960
        )
    )
}
