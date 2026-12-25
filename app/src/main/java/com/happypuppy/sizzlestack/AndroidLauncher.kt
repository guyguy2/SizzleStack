package com.happypuppy.sizzlestack

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.WindowInsets
import android.view.WindowManager
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.badlogic.gdx.backends.android.AndroidApplication
import com.badlogic.gdx.backends.android.AndroidApplicationConfiguration

private class AndroidHapticDriver(context: Context) : HapticDriver {
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    override fun tick() = buzz(14L, 90)
    override fun thump() = buzz(24L, 150)
    override fun heavy() = buzz(38L, 220)

    private fun buzz(ms: Long, amp: Int) {
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        try {
            v.vibrate(VibrationEffect.createOneShot(ms, amp))
        } catch (_: Exception) {
            // Safe no-op if emulator/device lacks haptic actuator.
        }
    }
}

class AndroidLauncher : AndroidApplication() {
    @Volatile private var cachedTopInsetPx: Float = 0f
    @Volatile private var cachedBottomInsetPx: Float = 0f
    @Volatile private var hasAppliedInsets: Boolean = false
    @Volatile private var firstFrameRendered: Boolean = false
    @Volatile private var cachedSystemReducedMotion: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        val splashStartMs = SystemClock.uptimeMillis()
        splashScreen.setKeepOnScreenCondition {
            !firstFrameRendered && (SystemClock.uptimeMillis() - splashStartMs) < SPLASH_MAX_HOLD_MS
        }
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else {
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
        }
        if (Build.VERSION.SDK_INT in Build.VERSION_CODES.R until Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            @Suppress("DEPRECATION")
            window.setDecorFitsSystemWindows(false)
            @Suppress("DEPRECATION")
            window.statusBarColor = Color.TRANSPARENT
            @Suppress("DEPRECATION")
            window.navigationBarColor = Color.TRANSPARENT
        }

        val config = AndroidApplicationConfiguration().apply {
            useAccelerometer = false
            useCompass = false
            useImmersiveMode = true
        }

        cachedSystemReducedMotion = readSystemReducedMotion()

        val bridge = PlatformBridge(
            hapticDriver = AndroidHapticDriver(applicationContext),
            safeInsetsPxProvider = { readWindowSafeInsetsPx() },
            systemReducedMotionProvider = { cachedSystemReducedMotion },
            appVersionName = BuildConfig.VERSION_NAME,
            appVersionCode = BuildConfig.VERSION_CODE,
            rateAppSubtitle = getString(R.string.rate_app_subtitle),
            privacyPolicyUrl = getString(R.string.privacy_policy_url),
            onRateApp = { openPlayStore() },
            onOpenPrivacyPolicy = { openExternalUrl(getString(R.string.privacy_policy_url)) },
            onFirstFrameRendered = { firstFrameRendered = true },
        )

        initialize(SizzleGdxGame(bridge = bridge), config)

        val decorView = window.decorView
        decorView.setOnApplyWindowInsetsListener { view, windowInsets ->
            val (topPx, bottomPx) = extractSafeInsetsPx(windowInsets)
            cachedTopInsetPx = topPx
            cachedBottomInsetPx = bottomPx
            hasAppliedInsets = true
            view.onApplyWindowInsets(windowInsets)
        }
        decorView.requestApplyInsets()
    }

    override fun onResume() {
        super.onResume()
        cachedSystemReducedMotion = readSystemReducedMotion()
    }

    private fun openPlayStore() {
        runOnUiThread {
            val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(marketIntent)
            } catch (_: ActivityNotFoundException) {
                openExternalUrl("https://play.google.com/store/apps/details?id=$packageName")
            }
        }
    }

    private fun openExternalUrl(url: String) {
        runOnUiThread {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                startActivity(webIntent)
            } catch (_: ActivityNotFoundException) {
                // Ignore safely if no browser installed.
            }
        }
    }

    private fun readWindowSafeInsetsPx(): Pair<Float, Float> {
        if (hasAppliedInsets) return cachedTopInsetPx to cachedBottomInsetPx
        val rootInsets = window?.decorView?.rootWindowInsets ?: return 0f to 0f
        return extractSafeInsetsPx(rootInsets)
    }

    private fun extractSafeInsetsPx(windowInsets: WindowInsets): Pair<Float, Float> {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val insets = windowInsets.getInsets(
                WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout()
            )
            return insets.top.toFloat() to insets.bottom.toFloat()
        }
        @Suppress("DEPRECATION")
        val sysTop = windowInsets.systemWindowInsetTop
        @Suppress("DEPRECATION")
        val sysBottom = windowInsets.systemWindowInsetBottom
        val topPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            maxOf(sysTop, windowInsets.displayCutout?.safeInsetTop ?: 0)
        } else {
            sysTop
        }
        val bottomPx = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            maxOf(sysBottom, windowInsets.displayCutout?.safeInsetBottom ?: 0)
        } else {
            sysBottom
        }
        return topPx.toFloat() to bottomPx.toFloat()
    }

    private fun readSystemReducedMotion(): Boolean {
        val animScale = try {
            Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1.0f)
        } catch (_: Exception) {
            1.0f
        }
        return animScale == 0f
    }

    companion object {
        private const val SPLASH_MAX_HOLD_MS = 1_200L
    }
}
