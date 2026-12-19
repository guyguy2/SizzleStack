package com.happypuppy.sizzlestack.ui

/**
 * Tap-to-skip Happy Puppy intro controller (~1.1 s), honoring Reduced Motion.
 */
class StartupSplashController(
    private val fadeInDuration: Float = 0.20f,
    private val holdDuration: Float = 0.78f,
    private val fadeOutDuration: Float = 0.22f,
    private val reducedMotionHoldDuration: Float = 0.85f,
) {
    private var elapsed: Float = 0f
    private var skipped: Boolean = false
    private var lastReducedMotion: Boolean = false

    val totalDuration: Float get() = fadeInDuration + holdDuration + fadeOutDuration

    val isActive: Boolean
        get() {
            if (skipped) return false
            val target = if (lastReducedMotion) reducedMotionHoldDuration else totalDuration
            return elapsed < target
        }

    val contentAlpha: Float
        get() {
            if (!isActive) return 0f
            if (lastReducedMotion) return 1f
            val holdEnd = fadeInDuration + holdDuration
            return when {
                elapsed < fadeInDuration -> (elapsed / fadeInDuration).coerceIn(0f, 1f)
                elapsed < holdEnd -> 1f
                else -> (1f - (elapsed - holdEnd) / fadeOutDuration).coerceIn(0f, 1f)
            }
        }

    val progress: Float
        get() {
            if (skipped) return 1f
            val vis = if (lastReducedMotion) reducedMotionHoldDuration else fadeInDuration + holdDuration
            return (elapsed / vis).coerceIn(0f, 1f)
        }

    fun step(rawDt: Float, reducedMotion: Boolean) {
        lastReducedMotion = reducedMotion
        if (!isActive) return
        elapsed += rawDt.coerceIn(0f, 0.05f)
    }

    fun skip(): Boolean {
        if (!isActive) return false
        skipped = true
        return true
    }
}
