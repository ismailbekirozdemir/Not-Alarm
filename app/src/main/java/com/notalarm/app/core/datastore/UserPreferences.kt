package com.notalarm.app.core.datastore

import com.notalarm.app.core.model.DismissChallengeType

enum class ThemePreset(
    val titleTr: String,
    val subtitleTr: String
) {
    STUDIO("Studio", "Endüstriyel, sıcak taş ve net hatlar"),
    PAPER("Paper", "Editorial kağıt tonu, sıfır gölge"),
    OBSIDIAN("Obsidian", "Saf AMOLED siyah ve keskin kontrast"),
    DYNAMIC("Dynamic", "Duvar kağıdına uyumlu Material You")
}

enum class ThemeMode(val titleTr: String) {
    SYSTEM("Sistem"),
    LIGHT("Açık"),
    DARK("Koyu")
}

enum class ObsidianAccent(
    val titleTr: String,
    val hex: Long
) {
    ICE("Buz", 0xFFE6EDF3),
    AMBER("Kehribar", 0xFFF5A623),
    VERMILION("Kızıl Turuncu", 0xFFFF5A36),
    SAGE("Adaçayı", 0xFF7FD1AE),
    COBALT("Kobalt", 0xFF6EA8FE)
}

enum class ShapeStyle(
    val titleTr: String,
    val cardRadiusDp: Int,
    val controlRadiusDp: Int
) {
    SHARP("Keskin", 4, 4),
    BALANCED("Dengeli", 12, 10),
    SOFT("Yumuşak", 20, 14)
}

enum class ClockFaceStyle(val titleTr: String) {
    DIGITAL_BOLD("Dijital"),
    MINIMAL("Minimal"),
    ANALOG("Analog")
}

enum class NotesLayout(val titleTr: String) {
    GRID("Izgara"),
    LIST("Liste")
}

data class UserPreferences(
    val themePreset: ThemePreset = ThemePreset.STUDIO,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val obsidianAccent: ObsidianAccent = ObsidianAccent.AMBER,
    val shapeStyle: ShapeStyle = ShapeStyle.BALANCED,
    val clockFaceStyle: ClockFaceStyle = ClockFaceStyle.DIGITAL_BOLD,
    val notesLayout: NotesLayout = NotesLayout.GRID,
    val defaultChallengeType: DismissChallengeType = DismissChallengeType.SWIPE,
    val defaultSnoozeMinutes: Int = 10,
    val defaultFadeInSeconds: Int = 15
)
