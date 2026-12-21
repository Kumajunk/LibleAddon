package net.kumajunk.libleaddon.features.impl.boss

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.clickgui.settings.impl.BooleanSetting
import com.odtheking.odin.clickgui.settings.impl.ColorSetting
import com.odtheking.odin.clickgui.settings.impl.DropdownSetting
import com.odtheking.odin.clickgui.settings.impl.NumberSetting
import com.odtheking.odin.clickgui.settings.impl.SelectorSetting
import com.odtheking.odin.events.MessageEvent
import com.odtheking.odin.events.LevelEvent
import com.odtheking.odin.events.core.on
import com.odtheking.odin.features.Module
import com.odtheking.odin.utils.Color
import com.odtheking.odin.utils.Colors
import com.odtheking.odin.utils.createSoundSettings
import com.odtheking.odin.utils.handlers.schedule
import com.odtheking.odin.utils.noControlCodes
import com.odtheking.odin.utils.playSoundSettings
import com.odtheking.odin.utils.render.textDim
import com.odtheking.odin.utils.skyblock.dungeon.DungeonClass
import com.odtheking.odin.utils.skyblock.dungeon.DungeonUtils
import net.kumajunk.libleaddon.LibleAddon.playerName
import net.minecraft.client.gui.GuiGraphicsExtractor

@AlwaysActive
object PreEnterNotifier : Module(
    name = "Pre Enter Notifier",
    description = "Notifies you when a player is at a device or melody terminal in Floor 7.",
) {
    // --- Phase 2 Detection Settings ---
    private val forceP2True by BooleanSetting("Force P2 True", false, desc = "Force Phase 2 detection to true for debugging. \nDon't Touch This Unless Testing!")
    private val drawCentered by BooleanSetting("Draw Centered", true, desc = "Keep notifications centered in their HUD box regardless of text length.")
    private const val CENTERED_WIDTH = 120

    private enum class NameDisplay { PLAYER_NAME, CLASS_NAME }
    private val nameDisplay by SelectorSetting("Name Display", NameDisplay.PLAYER_NAME, desc = "Show the player's name or their class in notifications. Both use the class color.")

    // --- EE Notifier Settings ---
    private val eeNotifyDisplayTime by NumberSetting("EE Display Time", 3.0, 1.0..10.0, 0.5, desc = "Duration to display the EE notification.")
    private val eeNotifierColor by ColorSetting("EE Notifier Color", Colors.MINECRAFT_RED, desc = "Color of the EE notification text.")
    private val eeSoundDropdown by DropdownSetting("EE Sound", desc = "")
    private val eeSoundSettings = createSoundSettings("EE Notification Sound", "entity.experience_orb.pickup") { eeSoundDropdown }
    
    private val eeHud by HUD("EE Notifier HUD", desc = "Displays EE device notifications on HUD.", toggleable = false, example = {
        textDimCentered(eeText(playerName ?: "Player", DungeonClass.MAGE, "At SS!"), eeNotifierColor, drawCentered)
    }) {
        if (drawEEHud) textDimCentered(eeMessage, eeNotifierColor, drawCentered)
    }

    // --- Melody Notifier Settings ---
    private val isNotifyMelody by BooleanSetting("Notify Melody", true, desc = "Enable Melody terminal notifications.")
    private val melodyNotifyDisplayTime by NumberSetting("Melody Display Time", 3.0, 1.0..10.0, 0.5, desc = "Duration to display the Melody notification.")
    private val melodyNotifyColor by ColorSetting("Melody Notifier Color", Colors.MINECRAFT_GREEN, desc = "Color of the Melody notification text.")
    private val melodySoundDropdown by DropdownSetting("Melody Sound", desc = "")
    private val melodySoundSettings = createSoundSettings("Melody Notification Sound", "entity.experience_orb.pickup") { melodySoundDropdown }

    private val melodyHud by HUD("Melody Notifier HUD", desc = "Displays Melody terminal notifications on HUD.", toggleable = false, example = {
        textDimCentered(melodyText(playerName ?: "Player", DungeonClass.MAGE, "25%"), melodyNotifyColor, drawCentered)
    }) {
        if (drawMelodyHud) textDimCentered(melodyMessage, melodyNotifyColor, drawCentered)
    }

    private val partyRegex = Regex("^Party > (?:.+ )?(\\w+): (.+)")
    private val eeRegex = Regex("\\b(at|inside|outside)\\b", RegexOption.IGNORE_CASE)
    // --- State ---
    private var isP2 = false
    private var drawEEHud = false
    private var eeCount = 0
    private var eeMessage = ""
    private var drawMelodyHud = false
    private var melodyCount = 0
    private var melodyMessage = ""

    init {
        // Boss Dialogue / Phase Detection
        on<MessageEvent.Chat> {
            val msg = message.noControlCodes
            
            // Phase 2 Detection
            if (msg == "[BOSS] Storm: Pathetic Maxor, just like expected.") {
                isP2 = true
            }
            if (msg == "[BOSS] Necron: All this, for nothing..." || msg.startsWith("Sending to server")) {
                isP2 = false
            }
        }

        // Player Chat Detection
        on<MessageEvent.Chat> {
            if (!enabled) return@on
            val msg = message.noControlCodes
            
            // Regex for Party chat: Party > [Rank] User: Message or Party > User: Message
            val match = partyRegex.find(msg) ?: return@on
            
            val (player, message) = match.destructured
            val lowerMessage = message.lowercase()

            val selfName = mc.player?.name?.string ?: return@on
            if (player == selfName) return@on

            val playerClass = DungeonUtils.dungeonTeammates.find { it.name == player }?.clazz

            // EE Notification (At/Inside/Outside)
            if ((isP2 || forceP2True) &&
                eeRegex.containsMatchIn(message)) {

                eeMessage = eeText(player, playerClass, message)
                drawEEHud = true
                playSoundSettings(eeSoundSettings())
                val id = ++eeCount
                schedule((eeNotifyDisplayTime * 20).toInt()) { if (id == eeCount) drawEEHud = false }
            }

            // Melody Notification
            if (isP2 && isNotifyMelody && (lowerMessage.contains("melody"))) {
                 if (lowerMessage.contains("%") || lowerMessage.contains("/")) {

                    // Extract progress
                    var progress = "25%" // Default/Fallback
                    val percentMatch = Regex("(\\d{1,3})%").find(message)
                    if (percentMatch != null) {
                        progress = percentMatch.value
                    } else {
                        val fractionMatch = Regex("(\\d+)\\s*/\\s*(\\d+)").find(message)
                        if (fractionMatch != null) {
                            val (num, den) = fractionMatch.destructured
                            val d = den.toIntOrNull()
                            if (d != null && d != 0) {
                                val p = (num.toInt() * 100) / d
                                progress = "$p%"
                            }
                        }
                    }
                    melodyMessage = melodyText(player, playerClass, progress)
                    drawMelodyHud = true
                    playSoundSettings(melodySoundSettings())
                    val id = ++melodyCount
                    schedule((melodyNotifyDisplayTime * 20).toInt()) { if (id == melodyCount) drawMelodyHud = false }
                 }
            }
        }

        // World Unload Reset
        on<LevelEvent.Load> {
            isP2 = false
            drawEEHud = false
            drawMelodyHud = false
        }
    }

    private fun eeText(player: String, clazz: DungeonClass?, message: String) =
        "${displayName(player, clazz)} is ${message.replaceFirstChar { it.lowercase() }.trimEnd('!')}!"

    private fun melodyText(player: String, clazz: DungeonClass?, progress: String) =
        "${displayName(player, clazz)} Has Melody! ($progress)"

    /**
     * 設定に応じてプレイヤー名かクラス名をクラスの色で返す。クラスが不明な場合は色なしのプレイヤー名を返す
     */
    private fun displayName(player: String, clazz: DungeonClass?): String {
        if (clazz == null || clazz == DungeonClass.EMPTY) return player
        val name = when (nameDisplay) {
            NameDisplay.PLAYER_NAME -> player
            NameDisplay.CLASS_NAME -> clazz.name.lowercase().replaceFirstChar { it.uppercase() }
        }
        return "§${clazz.colorCode}$name§r"
    }

    /**
     * 固定幅の枠の中央にテキストを描画する。枠の幅が変わらないため、文字数が変わっても中心は動かない
     * @return 編集画面の枠に使う幅と高さ
     */
    private fun GuiGraphicsExtractor.textDimCentered(text: String, color: Color, isCenter: Boolean): Pair<Int, Int> {
        if (!isCenter) return textDim(text, 0, 0, color)
        val (_, height) = textDim(text, (CENTERED_WIDTH - mc.font.width(text)) / 2, 0, color)
        return CENTERED_WIDTH to height
    }
}
