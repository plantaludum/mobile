package org.plantaludum.mobileapp.features.`quiz-play`.domain

/**
 * Text form of the settings kept in the device preferences: `level:EXPERT`, or
 * `custom:<plants>:<photos>:<names>:<limit>`. Changing it loses the settings stored by earlier
 * versions, which then fall back to [GameSettings.Default].
 */
fun GameSettings.encode(): String = when (this) {
    is GameSettings.Level -> "$LEVEL:${level.name}"
    is GameSettings.Custom -> listOf(CUSTOM, rules.plantCount, rules.photosPerQuestion, rules.names.name, rules.timeLimited).joinToString(":")
}

/** The stored settings, or [GameSettings.Default] when there are none or when they cannot be read. */
fun decodeGameSettings(stored: String?): GameSettings {
    val parts = stored?.split(":") ?: return GameSettings.Default
    val settings = when {
        parts.size == 2 && parts[0] == LEVEL -> GameLevel.entries.firstOrNull { it.name == parts[1] }?.let { GameSettings.Level(it) }
        parts.size == 5 && parts[0] == CUSTOM -> {
            val plants = parts[1].toIntOrNull()
            val photos = parts[2].toIntOrNull()
            val names = NameDisplay.entries.firstOrNull { it.name == parts[3] }
            val limited = parts[4].toBooleanStrictOrNull()
            if (plants == null || photos == null || names == null || limited == null) null
            else GameSettings.Custom(GameRules(plants, photos, names, limited))
        }
        else -> null
    }
    return settings ?: GameSettings.Default
}

private const val LEVEL = "level"
private const val CUSTOM = "custom"
