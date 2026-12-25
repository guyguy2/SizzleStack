package com.happypuppy.sizzlestack

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class R8AndEdgeToEdgeGuardTest {
    private fun resolveAppDir(): File {
        val cwd = File(System.getProperty("user.dir") ?: ".")
        return if (File(cwd, "proguard-rules.pro").exists()) cwd else File(cwd, "app")
    }

    @Test
    fun proguardRulesAvoidBlanketLibgdxKeepWildcards() {
        val proguardRules = File(resolveAppDir(), "proguard-rules.pro").readText()
        val activeLines = proguardRules.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .joinToString("\n")

        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.backends.android.**",
            !activeLines.contains("com.badlogic.gdx.backends.android.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.graphics.**",
            !activeLines.contains("com.badlogic.gdx.graphics.**"),
        )
        assertTrue(
            "proguard-rules.pro must not keep com.badlogic.gdx.utils.**",
            !activeLines.contains("com.badlogic.gdx.utils.**"),
        )
        assertTrue(
            "proguard-rules.pro must not suppress all libGDX warnings with -dontwarn com.badlogic.gdx.**",
            !activeLines.contains("-dontwarn com.badlogic.gdx.**"),
        )
        assertTrue(
            "proguard-rules.pro must preserve JNI native methods and descriptors",
            activeLines.contains("-keepclasseswithmembernames,includedescriptorclasses") &&
                activeLines.contains("native <methods>;"),
        )
    }

    @Test
    fun api35StylesOmitDeprecatedBarColorsAndUseAlwaysCutout() {
        val stylesV35File = File(resolveAppDir(), "src/main/res/values-v35/styles.xml")
        assertTrue("values-v35/styles.xml must exist", stylesV35File.exists())
        val stylesV35Xml = stylesV35File.readText()

        assertTrue(
            "values-v35/styles.xml must override Theme.SizzleStack.Base",
            stylesV35Xml.contains("Theme.SizzleStack.Base"),
        )
        assertTrue(
            "values-v35/styles.xml must set windowBackground",
            stylesV35Xml.contains("android:windowBackground"),
        )
        assertTrue(
            "values-v35/styles.xml must set always cutout mode",
            stylesV35Xml.contains("always"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated statusBarColor",
            !stylesV35Xml.contains("android:statusBarColor"),
        )
        assertTrue(
            "values-v35/styles.xml must omit deprecated navigationBarColor",
            !stylesV35Xml.contains("android:navigationBarColor"),
        )
    }

    @Test
    fun manifestOmitsInternetAndBuildTargetsApi36OrHigher() {
        val appDir = resolveAppDir()
        val manifestXml = File(appDir, "src/main/AndroidManifest.xml").readText()
        assertFalse(
            "AndroidManifest.xml must not request INTERNET permission",
            manifestXml.contains("android.permission.INTERNET"),
        )

        val gradleKts = File(appDir, "build.gradle.kts").readText()
        val targetMatch = Regex("""targetSdk\s*=\s*(\d+)""").find(gradleKts)
        assertTrue("build.gradle.kts must declare numeric targetSdk", targetMatch != null)
        val targetSdk = targetMatch!!.groupValues[1].toInt()
        assertTrue("targetSdk $targetSdk must be >= 36", targetSdk >= 36)
    }

    @Test
    fun manifestDeclaresGameCategoryAndSmallestScreenSizeConfigChange() {
        val manifestXml = File(resolveAppDir(), "src/main/AndroidManifest.xml").readText()
        val applicationTag = Regex("""<application\b[^>]*>""", setOf(RegexOption.DOT_MATCHES_ALL))
            .find(manifestXml)?.value ?: ""
        assertTrue(
            "AndroidManifest.xml <application> must declare android:appCategory=\"game\"",
            applicationTag.contains("android:appCategory=\"game\""),
        )

        val configChangesMatch = Regex("android:configChanges=\"([^\"]+)\"").find(manifestXml)
        assertTrue(
            "AndroidManifest.xml must declare android:configChanges on AndroidLauncher",
            configChangesMatch != null,
        )
        val configTokens = configChangesMatch!!.groupValues[1].split("|").map { it.trim() }
        assertTrue(
            "android:configChanges must include smallestScreenSize, found: $configTokens",
            configTokens.contains("smallestScreenSize"),
        )
    }

    @Test
    fun androidLauncherCachesSystemReducedMotionInsteadOfPerFrameIpc() {
        val launcherKt = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/sizzlestack/AndroidLauncher.kt",
        ).readText()

        val providerLambda = Regex("""systemReducedMotionProvider\s*=\s*\{[^}]*\}""")
            .find(launcherKt)?.value ?: ""
        assertTrue(
            "AndroidLauncher.kt must configure systemReducedMotionProvider",
            providerLambda.isNotEmpty(),
        )
        assertFalse(
            "systemReducedMotionProvider must not directly call readSystemReducedMotion() per frame",
            providerLambda.contains("readSystemReducedMotion"),
        )
        assertTrue(
            "AndroidLauncher.kt must cache reduced motion in a cachedSystemReducedMotion field",
            Regex("""var\s+cachedSystemReducedMotion\s*:\s*Boolean""").containsMatchIn(launcherKt) &&
                providerLambda.contains("cachedSystemReducedMotion"),
        )

        val onResumeMatch = Regex("""override\s+fun\s+onResume\s*\(\s*\)\s*\{""").find(launcherKt)
        val onResumeBody = onResumeMatch?.let { extractBraceBlock(launcherKt, it.range.last) } ?: ""
        assertTrue(
            "AndroidLauncher.kt must refresh cachedSystemReducedMotion in onResume()",
            onResumeBody.contains("cachedSystemReducedMotion") &&
                onResumeBody.contains("readSystemReducedMotion()"),
        )
    }

    @Test
    fun arcadeFontCoversAllCoreUiStringLiterals() {
        val appDir = resolveAppDir()
        val repoRoot = appDir.canonicalFile.parentFile
        val fntFile = File(appDir, "src/main/assets/fonts/arcade_ui.fnt")
        assertTrue("arcade_ui.fnt must exist", fntFile.exists())

        val supportedCodepoints = Regex("""char\s+id=(\d+)""")
            .findAll(fntFile.readText())
            .map { it.groupValues[1].toInt() }
            .toSet()
        assertTrue("arcade_ui.fnt must define glyph codepoints", supportedCodepoints.isNotEmpty())

        val relativeTargets = listOf(
            "core/src/main/kotlin/com/happypuppy/sizzlestack/ui/SizzleHudAndModals.kt",
            "core/src/main/kotlin/com/happypuppy/sizzlestack/ui/VirtualControls.kt",
            "core/src/main/kotlin/com/happypuppy/sizzlestack/render/SizzleRenderer.kt",
            "core/src/main/kotlin/com/happypuppy/sizzlestack/sim/SizzleEngine.kt",
            "core/src/main/kotlin/com/happypuppy/sizzlestack/sim/StageCatalog.kt",
            "core/src/main/kotlin/com/happypuppy/sizzlestack/PlatformBridge.kt",
        )

        val violations = mutableListOf<String>()
        for (relPath in relativeTargets) {
            val ktFile = File(repoRoot, relPath)
            assertTrue("Expected source file $relPath to exist", ktFile.exists())
            val source = ktFile.readText()
            for ((lineNumber, codepoint) in extractStringLiteralCodepoints(source)) {
                if (codepoint !in supportedCodepoints || codepoint > 126) {
                    val hex = codepoint.toString(16).uppercase().padStart(4, '0')
                    val ch = String(Character.toChars(codepoint))
                    violations.add("$relPath:$lineNumber unsupported char '$ch' (U+$hex, id=$codepoint)")
                }
            }
        }

        assertTrue(
            "All UI string literals must be supported by arcade_ui.fnt, found:\n${violations.joinToString("\n")}",
            violations.isEmpty(),
        )
    }

    @Test
    fun androidLauncherReadsSafeInsetsOnApi26Through29() {
        val launcherKt = File(
            resolveAppDir(),
            "src/main/java/com/happypuppy/sizzlestack/AndroidLauncher.kt",
        ).readText()

        assertTrue(
            "AndroidLauncher.kt must install setOnApplyWindowInsetsListener",
            launcherKt.contains("setOnApplyWindowInsetsListener"),
        )

        val api30Blocks = Regex("""if\s*\(\s*Build\.VERSION\.SDK_INT\s*>=\s*Build\.VERSION_CODES\.R\s*\)\s*\{""")
            .findAll(launcherKt)
            .map { extractBraceBlock(launcherKt, it.range.last) }
            .toList()
        assertFalse(
            "setOnApplyWindowInsetsListener must not be gated solely inside Build.VERSION.SDK_INT >= Build.VERSION_CODES.R",
            api30Blocks.any { it.contains("setOnApplyWindowInsetsListener") },
        )

        assertTrue(
            "AndroidLauncher.kt must read systemWindowInsetTop for API 26-29",
            launcherKt.contains("systemWindowInsetTop"),
        )
        assertTrue(
            "AndroidLauncher.kt must read systemWindowInsetBottom for API 26-29",
            launcherKt.contains("systemWindowInsetBottom"),
        )
        assertTrue(
            "AndroidLauncher.kt must read pre-API-30 displayCutout safe insets",
            Regex("""\.displayCutout(?!\s*\()""").containsMatchIn(launcherKt) &&
                launcherKt.contains("safeInsetTop") &&
                launcherKt.contains("safeInsetBottom"),
        )
    }

    private fun extractBraceBlock(source: String, openBraceIndex: Int): String {
        if (openBraceIndex < 0 || openBraceIndex >= source.length || source[openBraceIndex] != '{') {
            return ""
        }
        var depth = 0
        var i = openBraceIndex
        while (i < source.length) {
            when (source[i]) {
                '{' -> depth++
                '}' -> {
                    depth--
                    if (depth == 0) {
                        return source.substring(openBraceIndex, i + 1)
                    }
                }
            }
            i++
        }
        return source.substring(openBraceIndex)
    }

    private fun extractStringLiteralCodepoints(source: String): List<Pair<Int, Int>> {
        val result = mutableListOf<Pair<Int, Int>>()
        var i = 0
        var line = 1
        val n = source.length
        while (i < n) {
            val c = source[i]
            if (c == '\n') {
                line++
                i++
                continue
            }
            // Skip line comments
            if (c == '/' && i + 1 < n && source[i + 1] == '/') {
                i += 2
                while (i < n && source[i] != '\n') i++
                continue
            }
            // Skip block comments (including nested)
            if (c == '/' && i + 1 < n && source[i + 1] == '*') {
                var depth = 1
                i += 2
                while (i < n && depth > 0) {
                    if (source[i] == '\n') {
                        line++
                        i++
                    } else if (source[i] == '/' && i + 1 < n && source[i + 1] == '*') {
                        depth++
                        i += 2
                    } else if (source[i] == '*' && i + 1 < n && source[i + 1] == '/') {
                        depth--
                        i += 2
                    } else {
                        i++
                    }
                }
                continue
            }
            // Skip annotations like @Suppress("...")
            if (c == '@') {
                i++
                while (i < n && (source[i].isLetterOrDigit() || source[i] == '_' || source[i] == ':' || source[i] == '.')) {
                    i++
                }
                if (i < n && source[i] == '(') {
                    var parenDepth = 1
                    i++
                    while (i < n && parenDepth > 0) {
                        if (source[i] == '\n') line++
                        else if (source[i] == '(') parenDepth++
                        else if (source[i] == ')') parenDepth--
                        i++
                    }
                }
                continue
            }
            // Skip char literals
            if (c == '\'') {
                i++
                if (i < n && source[i] == '\\') i += 2 else i++
                if (i < n && source[i] == '\'') i++
                continue
            }
            // Inspect double-quoted string literals
            if (c == '"') {
                i++
                while (i < n && source[i] != '"') {
                    val ch = source[i]
                    if (ch == '\n') {
                        line++
                        i++
                        break
                    }
                    if (ch == '\\' && i + 1 < n) {
                        val next = source[i + 1]
                        if (next == 'u' && i + 5 < n) {
                            val hex = source.substring(i + 2, i + 6)
                            val cp = hex.toIntOrNull(16)
                            if (cp != null) {
                                result.add(line to cp)
                            }
                            i += 6
                        } else {
                            when (next) {
                                '"', '\\', '$' -> result.add(line to next.code)
                                'n', 'r', 't' -> Unit
                                else -> result.add(line to next.code)
                            }
                            i += 2
                        }
                        continue
                    }
                    if (ch == '$') {
                        if (i + 1 < n && source[i + 1] == '{') {
                            var braceDepth = 1
                            i += 2
                            while (i < n && braceDepth > 0) {
                                if (source[i] == '\n') line++
                                else if (source[i] == '{') braceDepth++
                                else if (source[i] == '}') braceDepth--
                                i++
                            }
                            continue
                        } else if (i + 1 < n && (source[i + 1].isLetter() || source[i + 1] == '_')) {
                            i += 2
                            while (i < n && (source[i].isLetterOrDigit() || source[i] == '_')) i++
                            continue
                        }
                    }
                    val cp = Character.codePointAt(source, i)
                    result.add(line to cp)
                    i += Character.charCount(cp)
                }
                if (i < n && source[i] == '"') i++
                continue
            }
            i++
        }
        return result
    }
}
