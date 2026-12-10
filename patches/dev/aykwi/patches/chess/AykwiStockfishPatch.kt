/* SPDX-License-Identifier: GPL-3.0-or-later
 * Independent aykwi Chess patch.

 */
package dev.aykwi.patches.chess

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.patch.document
import app.morphe.patcher.patch.resourceFile
import app.morphe.patcher.patch.stringOption
import app.morphe.patcher.patch.filePathOption
import org.w3c.dom.Element
import java.io.File
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.MutableMethodImplementation
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference
import com.android.tools.smali.dexlib2.immutable.ImmutableMethod
import com.android.tools.smali.dexlib2.immutable.ImmutableMethodParameter

import app.zaxor.patches.chess.premium.hidePremiumPatch
import app.zaxor.patches.chess.home.customHomePatch
import app.zaxor.patches.chess.home.customTabsPatch
import app.zaxor.patches.chess.gamereview.computerReviewPatch
import app.zaxor.patches.chess.gamereview.gameReviewPatch
import app.zaxor.patches.chess.gamereview.greatMovesPatch
import app.zaxor.patches.chess.arcade.arcadePatch
import app.zaxor.patches.chess.theme.amoledPatch
import app.zaxor.patches.chess.theme.accentPatch
import app.zaxor.patches.chess.discord.discordRpcPatch
import app.zaxor.patches.chess.board.coordinatesPatch
import app.zaxor.patches.chess.board.boardColorsPatch
import app.zaxor.patches.chess.board.blindfoldPatch
import app.zaxor.patches.chess.lichesspuzzle.lichessPuzzlesPatch
import app.zaxor.patches.chess.misc.keepScreenOnPatch
import app.zaxor.patches.chess.x0r.grayscaleStudyModePatch
import app.zaxor.patches.chess.x0r.outdoorBoardBrightnessPatch
import app.zaxor.patches.chess.x0r.openingStudyFlashcardsPatch
import app.zaxor.patches.chess.x0r.chessPerAppProxyRouterPatch
import app.zaxor.patches.chess.x0r.curatedPalettesPatch
import app.zaxor.patches.chess.x0r.highRefreshRatePatch
import app.zaxor.patches.chess.x0r.nightDimmerPatch
import app.zaxor.patches.chess.x0r.displayControlsPatch
import app.zaxor.patches.chess.x0r.typographyPatch
import app.zaxor.patches.chess.x0r.localCustomTitlePatch
import app.zaxor.patches.chess.x0r.quickMenuGesturePatch
import app.zaxor.patches.chess.x0r.cacheManagerPatch
import app.zaxor.patches.chess.x0r.chessColorblindHighlightPalettePatch
import app.zaxor.patches.chess.x0r.chessSessionTiltBreakGuardPatch
import app.zaxor.patches.chess.x0r.chessHighContrastClockA11yPatch
import app.zaxor.patches.chess.x0r.chessLocalPgnNotesVaultPatch
import app.zaxor.patches.chess.x0r.chessThermalBoardGovernorPatch
import app.zaxor.patches.chess.x0r.zenModePatch
import app.zaxor.patches.chess.x0r.doubleBackExitPatch
import app.zaxor.patches.chess.x0r.audioControlPatch
import app.zaxor.patches.chess.x0r.hapticControlPatch
import app.zaxor.patches.chess.x0r.sessionStatsPatch
import app.zaxor.patches.chess.x0r.speakMovesTtsPatch
import app.zaxor.patches.chess.x0r.pgnExportPatch
import app.zaxor.patches.chess.x0r.fenStudyVaultPatch
import app.zaxor.patches.chess.x0r.cloudEvalPatch
import app.zaxor.patches.chess.x0r.openingExplorerPatch
import app.zaxor.patches.chess.x0r.soundPacksPatch
import app.zaxor.patches.chess.x0r.blockTelemetryPatch
import app.zaxor.patches.chess.x0r.sanitizeLinksPatch
import app.zaxor.patches.chess.x0r.biometricAppLockPatch
import app.zaxor.patches.chess.stockfish.networkScanPatch
import app.zaxor.patches.chess.stockfish.stockfishPatch
import app.zaxor.patches.chess.ads.noAdsPatch
import app.zaxor.patches.chess.upsell.limitToastsPatch
import app.zaxor.patches.chess.arrows.arrowsPatch
import app.zaxor.patches.chess.arrows.arrowsReviewsPatch
import app.zaxor.patches.chess.timecontrol.shortTimeControlsPatch
import app.zaxor.patches.chess.misc.icon.launcherIconPatch
import app.zaxor.patches.chess.misc.crash.crashHandlerPatch
import app.zaxor.patches.chess.misc.logs.appLogsPatch
import app.zaxor.patches.chess.misc.rating.noRatingPromptsPatch
import app.zaxor.patches.chess.misc.settings.settingsPatch

import app.morphe.patcher.patch.classDefForEach
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableStringReference
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31c

private const val EXTENSION = "Ldev/chess/stockfish"

val aykwiStockfishPatch = patch(
    name = "aykwi Chess",
    description = "aykwi Chess: full board, review, Lichess, study, display, audio and privacy features; adapted GPL components with unified settings.",
    default = true,
) {
    compatibleWith(Compatibility(
        packageName = "com.chess",
        name = "Chess.com",
        signatures = setOf("aa8c9ff93efbdc4226a113e49fc9645b2c02092a314305da2d76be6cdf8abfc3"),
        targets = listOf(AppTarget(version = "4.10.33-googleplay", minSdk = 28)),
    ))
    category("aykwi · Stockfish")
    val appName by stringOption(key = "appName", default = "Chess · aykwi", title = "App name", description = "Launcher name after patching", required = true)
    val icon by stringOption(key = "icon", default = "knight", values = mapOf("Chess knight" to "knight", "Original" to "original"), title = "Launcher icon", description = "Icon preset", required = true)
    val customIcon by filePathOption(key = "customIcon", title = "Custom icon PNG", description = "Optional square PNG, overrides preset", required = false, allowedExtensions = listOf("png"))
    dependsOn(hidePremiumPatch, customHomePatch, customTabsPatch, computerReviewPatch, gameReviewPatch, greatMovesPatch, arcadePatch, amoledPatch, accentPatch, discordRpcPatch, coordinatesPatch, boardColorsPatch, blindfoldPatch, lichessPuzzlesPatch, keepScreenOnPatch, grayscaleStudyModePatch, outdoorBoardBrightnessPatch, openingStudyFlashcardsPatch, chessPerAppProxyRouterPatch, curatedPalettesPatch, highRefreshRatePatch, nightDimmerPatch, displayControlsPatch, typographyPatch, localCustomTitlePatch, quickMenuGesturePatch, cacheManagerPatch, chessColorblindHighlightPalettePatch, chessSessionTiltBreakGuardPatch, chessHighContrastClockA11yPatch, chessLocalPgnNotesVaultPatch, chessThermalBoardGovernorPatch, zenModePatch, doubleBackExitPatch, audioControlPatch, hapticControlPatch, sessionStatsPatch, speakMovesTtsPatch, pgnExportPatch, fenStudyVaultPatch, cloudEvalPatch, openingExplorerPatch, soundPacksPatch, blockTelemetryPatch, sanitizeLinksPatch, biometricAppLockPatch, networkScanPatch, stockfishPatch, noAdsPatch, limitToastsPatch, arrowsPatch, arrowsReviewsPatch, shortTimeControlsPatch, launcherIconPatch, crashHandlerPatch, appLogsPatch, noRatingPromptsPatch, settingsPatch)
    extendWith("extensions/aykwi-stockfish.mpe")

    execute {
        // Rebrand visible runtime text, preserving author names, URLs and GPL notices.
        val brandedTypes = mutableListOf<String>()
        classDefForEach { cls ->
            if (cls.type.startsWith("Lapp/zaxor/extension/chess/") && cls.methods.any { method ->
                    method.implementation?.instructions?.any {
                        ((it as? ReferenceInstruction)?.reference as? StringReference)?.string?.contains("Chess X0R") == true
                    } == true
                }) brandedTypes += cls.type
        }
        for (type in brandedTypes) for (method in mutableClassDefBy(type).methods) {
            val body = method.implementation ?: continue
            for ((index, instruction) in body.instructions.toList().withIndex()) {
                if (instruction.opcode != Opcode.CONST_STRING && instruction.opcode != Opcode.CONST_STRING_JUMBO) continue
                val original = ((instruction as ReferenceInstruction).reference as StringReference).string
                if (!original.contains("Chess X0R") || original.contains("Copyright") || original.contains("https://")) continue
                val text = original.replace("Chess X0R Studio", "aykwi Chess").replace("Chess X0R", "aykwi Chess")
                val reg = (instruction as OneRegisterInstruction).registerA
                val ref = ImmutableStringReference(text)
                body.replaceInstruction(index, if (instruction.opcode == Opcode.CONST_STRING)
                    BuilderInstruction21c(Opcode.CONST_STRING, reg, ref) else BuilderInstruction31c(Opcode.CONST_STRING_JUMBO, reg, ref))
            }
        }

        val application = mutableClassDefBy("Lcom/chess/MainApplication;").methods.single {
            it.name == "onCreate" && it.parameterTypes.isEmpty()
        }
        if (application.instructions.any { ((it as? ReferenceInstruction)?.reference as? MethodReference)?.definingClass == "$EXTENSION/StockfishBridge;" })
            throw PatchException("aykwi Stockfish is already installed. Patch an original APK instead.")
        val bootstrap = application.instructions.indexOfFirst {
            val ref = (it as? ReferenceInstruction)?.reference as? MethodReference
            ref?.definingClass == "Lapp/zaxor/extension/chess/Utils;" && ref.name == "onApplicationCreate"
        }
        if (bootstrap < 0) throw PatchException("Application onCreate super call not found")
        application.addInstructions(bootstrap + 1,
            "invoke-static/range {p0 .. p0}, $EXTENSION/StockfishBridge;->initialize(Landroid/content/Context;)V")

        mutableClassDefBy("Lapp/zaxor/extension/chess/stockfish/Analysis;").methods.single {
            it.name == "enabled" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "const/4 v0, 0x0\nreturn v0")
        mutableClassDefBy("Lapp/zaxor/extension/chess/stockfish/Analysis;").methods.single {
            it.name == "arrows" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "const/4 v0, 0x0\nreturn v0")
        mutableClassDefBy("Lapp/zaxor/extension/chess/stockfish/Analysis;").methods.single {
            it.name == "publish" && it.parameterTypes.firstOrNull() == "Ljava/lang/String;"
        }.addInstructions(0, "invoke-static/range {p0 .. p1}, $EXTENSION/ExternalAnalysis;->receive(Ljava/lang/String;Ljava/lang/Object;)V")
        mutableClassDefBy("Lapp/zaxor/extension/chess/Utils;").methods.single {
            it.name == "resourceId" && it.parameterTypes.toList() == listOf("Ljava/lang/String;", "Ljava/lang/String;")
        }.addInstructions(0, "invoke-static/range {p0 .. p1}, $EXTENSION/ResourceBridge;->lookup(Ljava/lang/String;Ljava/lang/String;)I\nmove-result v0\nreturn v0")
        mutableClassDefBy("Lapp/zaxor/extension/chess/settings/QuickMenuDialog;").methods.single {
            it.name == "show" && it.parameterTypes.size == 1
        }.addInstructions(0, "invoke-static/range {p0 .. p0}, $EXTENSION/FullSettings;->quickMenu(Landroid/app/Activity;)V\nreturn-void")
        mutableClassDefBy("Lapp/zaxor/extension/chess/settings/QuickMenuDialog;").methods.single {
            it.name == "dismissActive" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "invoke-static {}, $EXTENSION/FullSettings;->dismissQuickMenu()V")
        mutableClassDefBy("Lapp/zaxor/extension/chess/settings/ChessX0RSettingsActivity;").methods.single {
            it.name == "ensureMounted" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "invoke-static/range {p0 .. p0}, $EXTENSION/FullSettings;->mount(Landroid/app/Activity;)V\nreturn-void")
        mutableClassDefBy("Lapp/zaxor/extension/chess/settings/ChessX0RSettingsActivity;").methods.single {
            it.name == "render" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "invoke-static/range {p0 .. p0}, $EXTENSION/FullSettings;->render(Landroid/app/Activity;)V\nreturn-void")
        mutableClassDefBy("Lapp/zaxor/extension/chess/settings/ChessX0RSettingsActivity;").methods.single {
            it.name == "title" && it.parameterTypes.isEmpty()
        }.addInstructions(0, "const-string v0, \"aykwi · Chess\"\nreturn-object v0")
        resourceFile("res/drawable/morphe_patches_icon.xml").writeText("""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="24dp" android:height="24dp" android:viewportWidth="24" android:viewportHeight="24"><path android:fillColor="#A3CC54" android:pathData="M4,5h16v2h-16zM4,11h16v2h-16zM4,17h16v2h-16z"/></vector>""")
        document("res/values/strings.xml").use { doc ->
            val strings = doc.getElementsByTagName("string")
            for (i in 0 until strings.length) {
                val el = strings.item(i) as Element
                if (el.getAttribute("name") == "morphe_settings_title") el.textContent = "aykwi · Настройки"
            }
        }

        // Role-aware Compose token getters: board colours are deliberately excluded.
        var themed = 0
        for (variant in listOf("DARK_MODE", "LIGHT_MODE")) {
            val colors = mutableClassDefBy("Lcom/chess/designsystem/tokens/StandardChessComColorScheme\$$variant;")
            for (method in colors.methods.toList()) {
                if (method.returnType != "J" || method.parameterTypes.isNotEmpty() || method.implementation == null) continue
                val field = method.instructions.mapNotNull { ((it as? ReferenceInstruction)?.reference as? FieldReference)?.name }.firstOrNull() ?: continue
                val role = when {
                    field in setOf("bgSurface", "bgPrimary", "bgSecondary", "bgSecondaryAlt", "bgTertiary", "bgQuaternary", "bgPanel", "bgContainerDark", "bgContainerLight", "bgOpaque", "bgOpaqueLighter", "bgInput", "bgNeutral", "bgGradientTop", "bgGradientBottom") -> 1
                    field == "bgSuccess" -> 6
                    field in setOf("iconBrand", "textBrand", "textLink", "textLinkHovered", "borderActive", "borderSelected") -> 2
                    field in setOf("textDefault", "textDefaultHovered", "textBolder", "textBoldest", "iconDefault", "iconBolder", "iconBoldest") -> 4
                    field in setOf("textSubtle", "textPlaceholder", "iconSubtle") -> 5
                    else -> continue
                }
                val ret = method.instructions.indexOfLast { it.opcode == Opcode.RETURN_WIDE }
                if (ret < 0 || method.implementation!!.registerCount != 3) throw PatchException("Unexpected palette getter: $field")
                method.addInstructions(ret, "const/4 v2, $role\ninvoke-static/range {v0 .. v2}, $EXTENSION/Appearance;->color(JI)J\nmove-result-wide v0")
                themed++
            }
        }
        if (themed < 30) throw PatchException("Incomplete Compose palette hook: $themed")

        // The app paints its theme image over the palette. Override that image at
        // the two owning activities and the shared Compose provider, not at the
        // generic Drawable painter (which also paints avatars and chess pieces).
        for (owner in listOf("Lcom/chess/home/HomeActivity;", "Lcom/chess/utils/android/basefragment/BaseActivity;")) {
            mutableClassDefBy(owner).methods.single {
                it.name == "j3" && it.parameterTypes.toList() == listOf("Landroid/graphics/drawable/Drawable;")
            }.addInstructions(0, "invoke-static/range {p1 .. p1}, $EXTENSION/Appearance;->background(Landroid/graphics/drawable/Drawable;)Landroid/graphics/drawable/Drawable;\nmove-result-object p1")
        }
        val theme = mutableClassDefBy("Lcom/chess/palette/core/theme/b;").methods.single { it.name == "a" }
        // In this version p5's bit 2 replaces the supplied image with null. Apply
        // our background at the final local that is passed to the lambda instead.
        val backgroundStores = theme.instructions.withIndex().filter {
            val ref = (it.value as? ReferenceInstruction)?.reference as? MethodReference
            ref?.definingClass == "Lcom/chess/palette/components/layouts/b;" && ref.name == "<init>"
        }
        if (backgroundStores.isEmpty()) throw PatchException("Shared theme background constructor not found")
        // Setting p1 and clearing the default-image bit supplies black even for
        // call sites that use the default background argument.
        theme.addInstructions(0, """
            invoke-static/range {p1 .. p1}, $EXTENSION/Appearance;->background(Landroid/graphics/drawable/Drawable;)Landroid/graphics/drawable/Drawable;
            move-result-object p1
            invoke-static/range {p5 .. p5}, $EXTENSION/Appearance;->backgroundMask(I)I
            move-result p5
        """.trimIndent())

        resourceFile("lib/arm64-v8a/libstockfish.so").apply {
            parentFile.mkdirs()
            val stream = object {}.javaClass.classLoader.getResourceAsStream("engine/stockfish-arm64")
                ?: throw PatchException("Bundled Stockfish engine missing")
            stream.use { input -> outputStream().use { input.copyTo(it) } }
        }
        document("AndroidManifest.xml").use { doc ->
            val ns = "http://schemas.android.com/apk/res/android"
            val app = doc.getElementsByTagName("application").item(0) as Element
            app.setAttributeNS(ns, "android:extractNativeLibs", "true")
            val label = appName?.trim().orEmpty()
            if (label.isEmpty() || label.length > 80) throw PatchException("App name must be 1–80 characters")
            app.setAttributeNS(ns, "android:label", label)
            val custom = customIcon?.takeIf { it.isNotBlank() }?.let(::File)
            var iconRef: String? = null
            if (custom != null) {
                val bytes = custom.readBytes()
                if (bytes.size > 4 * 1024 * 1024 || bytes.size < 24 || bytes.take(8) != listOf(137,80,78,71,13,10,26,10).map { it.toByte() }) throw PatchException("Select a PNG under 4 MB")
                resourceFile("res/drawable/aykwi_launcher.png").apply { parentFile.mkdirs(); writeBytes(bytes) }
                iconRef = "@drawable/aykwi_launcher"
            } else if (icon == "knight") {
                resourceFile("res/drawable/aykwi_launcher.xml").writeText("""<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108"><path android:fillColor="#10150E" android:pathData="M0,0h108v108h-108z"/><path android:fillColor="#B8DC76" android:pathData="M31,80h48v7h-48zM36,75L40,60L58,48L46,43L35,53L27,47L37,27L51,22L56,14L62,25C80,31 82,48 72,60L67,75z"/><path android:fillColor="#10150E" android:pathData="M48,33h5v5h-5z"/></vector>""")
                iconRef = "@drawable/aykwi_launcher"
            }
            if (iconRef != null) { app.setAttributeNS(ns, "android:icon", iconRef); app.setAttributeNS(ns, "android:roundIcon", iconRef) }
            for (tag in listOf("activity", "activity-alias")) {
                val nodes = doc.getElementsByTagName(tag)
                for (i in 0 until nodes.length) {
                    val node = nodes.item(i) as Element
                    val categories = node.getElementsByTagName("category")
                    if ((0 until categories.length).any { (categories.item(it) as Element).getAttributeNS(ns, "name") == "android.intent.category.LAUNCHER" }) {
                        node.setAttributeNS(ns, "android:label", label)
                        if (iconRef != null) { node.setAttributeNS(ns, "android:icon", iconRef); node.setAttributeNS(ns, "android:roundIcon", iconRef) }
                    }
                }
            }
        }

        for ((type, renderer) in listOf(
            "Lcom/chess/chessboard/view/ChessBoardView;" to "drawLegacy",
            "Lcom/chess/chessboard/v2/ChessBoardView;" to "drawModern",
        )) {
            val board = mutableClassDefBy(type)
            val existing = board.methods.firstOrNull { it.name == "dispatchDraw" && it.parameterTypes.toList() == listOf("Landroid/graphics/Canvas;") }
            if (existing == null) {
                val method = MutableMethod(ImmutableMethod(
                    type, "dispatchDraw", listOf(ImmutableMethodParameter("Landroid/graphics/Canvas;", null, "canvas")),
                    "V", AccessFlags.PROTECTED.value, null, null, MutableMethodImplementation(2),
                ))
                method.addInstructions(0, """
                    invoke-super {p0, p1}, Landroid/view/ViewGroup;->dispatchDraw(Landroid/graphics/Canvas;)V
                    invoke-static {p0, p1}, $EXTENSION/GlobalOverlay;->$renderer(Landroid/view/View;Landroid/graphics/Canvas;)V
                    return-void
                """.trimIndent())
                board.methods.add(method)
            } else {
                // Keep existing draw hooks, invoking our layer after every normal return.
                existing.instructions.indices.filter { existing.instructions[it].opcode == Opcode.RETURN_VOID }
                    .reversed().forEach { index -> existing.addInstructions(index,
                        "invoke-static/range {p0 .. p1}, $EXTENSION/GlobalOverlay;->$renderer(Landroid/view/View;Landroid/graphics/Canvas;)V") }
            }
        }

        val settings = mutableClassDefBy("Lcom/chess/features/settings/main/SettingsFragment;").methods.single { it.name == "onCreateView" }
        val returns = settings.instructions.withIndex().filter { it.value.opcode == Opcode.RETURN_OBJECT }
        if (returns.size != 1) throw PatchException("Unexpected settings view return paths")
        val result = (returns.single().value as OneRegisterInstruction).registerA
        settings.addInstructions(returns.single().index, """
            invoke-static/range {v$result .. v$result}, $EXTENSION/SettingsPanel;->wrap(Landroid/view/View;)Landroid/view/View;
            move-result-object v$result
        """.trimIndent())

        val parse = mutableClassDefBy("Lcom/chess/analysis/enginelocal/PositionAnalysis;").methods.single {
            it.name == "a" && AccessFlags.STATIC.isSet(it.accessFlags) && it.parameterTypes.lastOrNull() == "Ljava/lang/String;"
        }
        parse.addInstructions(0, """
            invoke-static/range {p3 .. p3}, $EXTENSION/StockfishBridge;->transform(Ljava/lang/String;)Ljava/lang/String;
            move-result-object p3
        """.trimIndent())

    }
}
