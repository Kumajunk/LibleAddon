package net.kumajunk.libleaddon.features.impl.boss

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.clickgui.settings.impl.BooleanSetting
import com.odtheking.odin.clickgui.settings.impl.ColorSetting
import com.odtheking.odin.events.MessageEvent
import com.odtheking.odin.events.LevelEvent
import com.odtheking.odin.events.TickEvent
import com.odtheking.odin.events.core.on
import com.odtheking.odin.features.Module
import com.odtheking.odin.utils.Color
import com.odtheking.odin.utils.alert
import com.odtheking.odin.utils.noControlCodes
import com.odtheking.odin.utils.render.text
import com.odtheking.odin.utils.render.textDim

/**
 * Floor7 P1フェーズ中にEnergy Crystalを所持している場合、配置を促す通知をHUDに表示するモジュール
 */
@AlwaysActive
object CrystalNotifier : Module(
    name = "Crystal Notifier",
    description = "Displays a notification when you are holding an Energy Crystal during P1."
) {
    // 設定項目
    private val notifyColor by ColorSetting(
        name = "Notify Color",
        default = Color(255, 85, 85),
        allowAlpha = false,
        desc = "Color of the 'Place Crystal!' notification text."
    )

    private val notifyPlaced by BooleanSetting(
        name = "Notify placed crystal",
        desc = "Sends a notification when the crystal is successfully placed."
    )

    // P1フェーズ状態管理（Maxor開始～Storm開始）
    private var isP1 = false

    private var hasCrystal = false

    // チャットパターン
    private val maxorPattern = Regex("""^\[BOSS] Maxor: (.+)$""")
    private val stormPattern = Regex("""^\[BOSS] Storm: (.+)$""")

    // HUD設定
    private val notifyHud by HUD("Crystal Notifier", desc = "Displays 'Place Crystal!' notification.", toggleable = false, example = { textDim("Place Crystal!", 0, 0, notifyColor) }) {
        if (isP1 && hasCrystal) text("Place Crystal!", 0, 0, notifyColor)
    }

    init {
        // Maxorのセリフ検知でP1開始
        on<MessageEvent.Chat> {
            val msg = message.noControlCodes
            if (maxorPattern.matches(msg)) {
                isP1 = true
            }
            // Stormのセリフ検知でP1終了
            if (stormPattern.matches(msg)) {
                isP1 = false
                hasCrystal = false
            }
        }

        // スロット8（ホットバー右端）のアイテムをチェック
        on<TickEvent.End> {
            if (!isP1) return@on
            val item = mc.player?.inventory?.getItem(8) ?: return@on
            val holding = item.hoverName.string.noControlCodes.contains("Energy Crystal")
            if (hasCrystal && !holding && notifyPlaced && enabled) alert("§aPlaced!", true)
            hasCrystal = holding
        }

        // ワールドロード時にリセット
        on<LevelEvent.Load> {
            isP1 = false
            hasCrystal = false
        }
    }
}