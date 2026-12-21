package net.kumajunk.libleaddon.features.impl.dungeon

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.events.TickEvent
import com.odtheking.odin.events.LevelEvent
import com.odtheking.odin.events.core.on
import com.odtheking.odin.features.Module
import com.odtheking.odin.utils.skyblock.dungeon.DungeonUtils
import net.kumajunk.libleaddon.utils.addonMessage

@AlwaysActive
object AutoPotionBag : Module(
    name = "Auto Open Potion Bag",
    description = "Automatically open the potion bag when entering a dungeon."
) {
    private var bagOpened = false

    init {
        on<LevelEvent.Load> {
            bagOpened = false
        }

        on<TickEvent.End> {
            if (bagOpened || !DungeonUtils.inDungeons) return@on
            if (!enabled) {
                bagOpened = true // 入場後にオンにしても開かない
                return@on
            }
            if (mc.gui.screen() != null) return@on

            addonMessage("§aOpening Potion Bag.")
            mc.player?.connection?.sendCommand("potionbag")
            bagOpened = true
        }
    }
}