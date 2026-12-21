package net.kumajunk.libleaddon.features.impl.boss

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.clickgui.settings.impl.BooleanSetting
import com.odtheking.odin.clickgui.settings.impl.SelectorSetting
import com.odtheking.odin.events.MessageEvent
import com.odtheking.odin.events.LevelEvent
import com.odtheking.odin.events.core.on
import com.odtheking.odin.features.Module
import com.odtheking.odin.utils.alert
import com.odtheking.odin.utils.noControlCodes
import com.odtheking.odin.utils.sendCommand
import com.odtheking.odin.utils.toFixed
import net.kumajunk.libleaddon.utils.addonMessage

@AlwaysActive
object StormKillTime : Module(
    name = "Storm Kill Time",
    description = "test"
) {
    private enum class Format { TYPE1, TYPE2 }
    private val displayFormat by SelectorSetting(
        name = "Display format",
        default = Format.TYPE1,
        desc = "Choose the counting format for displaying kill times."
    )

    private val announceInParty by BooleanSetting(
        name = "Announce in Party",
        desc = "Whether Storm kill times are announced in the party."
    )
    // Stormのセリフパターン (Crush攻撃検出)
    private val crushPattern = Regex("""^\[BOSS] Storm: (Ouch, that hurt!|Oof)$""")

    // type1
    private val crushTime: MutableList<Long> = mutableListOf()
    private val totalTimes: MutableList<Long> = mutableListOf()

    // type2
    private var stormStartTime = 0L

    init {
        // Crushパターン検出でタイマー開始
        on<MessageEvent.Chat> {
            val msg = message.noControlCodes
            if (crushPattern.matches(msg)) crushTime.add(System.currentTimeMillis())
            if (msg.contains("[BOSS] Storm: Pathetic Maxor, just like expected.")) stormStartTime = System.currentTimeMillis()

            val killed = msg.contains("I should have known that I stood no chance")
            if (!killed && !msg.contains("Storm is enraged")) return@on

            val now = System.currentTimeMillis()
            val sinceCrush = crushTime.lastOrNull()?.let { now - it }
            sinceCrush?.let { totalTimes.add(it) }
            if (!enabled) return@on

            val action = if (killed) "killed" else "enraged"
            if (displayFormat == Format.TYPE1) {
                val time = ((sinceCrush ?: return@on) / 1000.0).toFixed(3)
                val total = (totalTimes.sum() / 1000.0).toFixed(3)
                addonMessage("§fStorm $action in §b${time}s§f!" + if (killed) " Took §b${total}s §ftotal." else "")
                if (announceInParty) sendCommand("pc Storm $action in ${time}s!" + if (killed) " Took ${total}s total." else "")
            } else {
                if (stormStartTime == 0L) return@on // 開始時刻が不明
                val time = ((now - stormStartTime) / 1000.0).toFixed(2)
                addonMessage("§fStorm $action in §b${time}s§f!")
                if (announceInParty) sendCommand("pc Storm $action in ${time}s!")
                alert(time)
            }
        }

        // ワールドロード時にリセット
        on<LevelEvent.Load> {
            crushTime.clear()
            totalTimes.clear()
            stormStartTime = 0L
        }
    }
}