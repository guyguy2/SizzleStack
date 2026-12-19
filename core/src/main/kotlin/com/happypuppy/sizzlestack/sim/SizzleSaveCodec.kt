package com.happypuppy.sizzlestack.sim

/**
 * Pure-Kotlin corruption-safe save/preferences codec.
 */
data class SizzleSaveData(
    val highScore: Int = 0,
    val settings: SizzleSettings = SizzleSettings(),
)

object SizzleSaveCodec {
    private const val VERSION = 1

    fun encode(data: SizzleSaveData): String = buildString {
        append("v").append(VERSION)
        append("|hs=").append(data.highScore.coerceAtLeast(0))
        append("|sfx=").append(if (data.settings.soundEnabled) 1 else 0)
        append("|bgm=").append(if (data.settings.musicEnabled) 1 else 0)
        append("|hap=").append(if (data.settings.hapticsEnabled) 1 else 0)
        append("|rm=").append(if (data.settings.reducedMotion) 1 else 0)
        append("|mode=").append(data.settings.mode.name)
        append("|ctrl=").append(data.settings.controlLayout.name)
        append("|hand=").append(data.settings.handedness.name)
        append("|apron=").append(data.settings.apronTheme.name)
    }

    fun decode(raw: String?): SizzleSaveData {
        if (raw.isNullOrBlank()) return SizzleSaveData()
        return try {
            val map = HashMap<String, String>()
            val parts = raw.split('|')
            for (p in parts) {
                val eq = p.indexOf('=')
                if (eq > 0 && eq < p.length - 1) {
                    map[p.substring(0, eq)] = p.substring(eq + 1)
                }
            }
            val hs = map["hs"]?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val settings = SizzleSettings(
                soundEnabled = (map["sfx"]?.toIntOrNull() ?: 1) != 0,
                musicEnabled = (map["bgm"]?.toIntOrNull() ?: 1) != 0,
                hapticsEnabled = (map["hap"]?.toIntOrNull() ?: 1) != 0,
                reducedMotion = (map["rm"]?.toIntOrNull() ?: 0) != 0,
                mode = parseEnum(map["mode"], GameMode.DELUXE),
                controlLayout = parseEnum(map["ctrl"], ControlLayout.DPAD),
                handedness = parseEnum(map["hand"], Handedness.LEFT_DPAD),
                apronTheme = parseEnum(map["apron"], ApronTheme.BENNY),
            )
            SizzleSaveData(highScore = hs, settings = settings)
        } catch (_: Exception) {
            SizzleSaveData()
        }
    }

    private inline fun <reified T : Enum<T>> parseEnum(value: String?, fallback: T): T {
        if (value == null) return fallback
        return enumValues<T>().firstOrNull { it.name == value } ?: fallback
    }
}
