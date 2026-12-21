package net.kumajunk.libleaddon.features.impl.render

import com.odtheking.odin.clickgui.settings.AlwaysActive
import com.odtheking.odin.clickgui.settings.impl.MapSetting
import com.odtheking.odin.features.Module
import com.odtheking.odin.features.impl.render.ClickGUIModule.PanelData
import net.kumajunk.libleaddon.LibleAddon

/**
 * Stores the panel positions of the addon's Click GUI in the addon's own config.
 */
@AlwaysActive
object LibleGUI : Module(
    name = "LibleAddon GUI(LA)",
    description = "Opens the LibleAddon Click GUI when the keybind is pressed."
) {
    val panelSetting by MapSetting("Panel Data", mutableMapOf<String, PanelData>())

    override fun onKeybind() {
        mc.setScreenAndShow(LibleAddon.clickGUI)
    }
}
