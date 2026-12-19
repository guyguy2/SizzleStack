package com.happypuppy.sizzlestack

interface HapticDriver {
    fun tick()
    fun thump()
    fun heavy()
}

object NoOpHapticDriver : HapticDriver {
    override fun tick() = Unit
    override fun thump() = Unit
    override fun heavy() = Unit
}

class PlatformBridge(
    val hapticDriver: HapticDriver = NoOpHapticDriver,
    val safeInsetsPxProvider: () -> Pair<Float, Float> = { 0f to 0f },
    val systemReducedMotionProvider: () -> Boolean = { false },
    val appVersionName: String = "1.0.0",
    val appVersionCode: Int = 1,
    val rateAppSubtitle: String = "Rate on Google Play",
    val privacyPolicyUrl: String = "https://happypuppyapps.com/sizzle-stack/privacy.html",
    val onRateApp: () -> Unit = {},
    val onOpenPrivacyPolicy: () -> Unit = {},
    val onFirstFrameRendered: () -> Unit = {},
)
