package net.kumajunk.libleaddon.features.impl.dungeon

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.clickgui.settings.impl.ColorSetting
import com.odtheking.odin.events.TickEvent
import com.odtheking.odin.events.core.on
import com.odtheking.odin.events.core.onReceive
import com.odtheking.odin.features.Module
import com.odtheking.odin.utils.Color
import com.odtheking.odin.utils.render.text
import com.odtheking.odin.utils.render.textDim
import net.minecraft.network.protocol.game.ClientboundSoundPacket
import net.minecraft.sounds.SoundEvents

@AlwaysActive
object ShieldCooldown : Module(
    name = "Shield Cooldown",
    description = "Displays the cooldown of the Wither Shield ability."
){
    private val color by ColorSetting("Color", Color(85, 255, 255), false, desc = "Color of the timer text on HUD.")

    private val hud by HUD("Shield Cooldown", desc = "Displays the cooldown of the Wither Shield ability.", toggleable = false, example = { textDim("5.00", 0, 0, color) }) {
        if (cooldown > 0) {
            val seconds = cooldown / 20.0
            text(String.format("%.2f", seconds), 0, 0, color)
        }
    }

    var cooldown = 0

    init {
        onReceive<ClientboundSoundPacket> { event ->
            val packet = event.packet as? ClientboundSoundPacket ?: return@onReceive
            if (packet.sound.value() == SoundEvents.ZOMBIE_VILLAGER_CURE && packet.pitch == 0.6984127f && packet.volume == 1.0f) {
                cooldown = 100
            }
        }

        on<TickEvent.Server> {
            if (cooldown == 0) return@on
            cooldown--
            if (cooldown < 0) cooldown = 0
        }
    }
}