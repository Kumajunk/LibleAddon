package net.kumajunk.libleaddon

import com.odtheking.odin.OdinMod
import com.odtheking.odin.OdinMod.mc
import com.odtheking.odin.OdinMod.scope
import com.odtheking.odin.clickgui.ClickGUI
import com.odtheking.odin.clickgui.ui.Panel
import com.odtheking.odin.config.ModuleConfig
import com.odtheking.odin.events.core.EventBus
import com.odtheking.odin.features.ModuleManager
import com.odtheking.odin.features.impl.render.ClickGUIModule.PanelData
import com.odtheking.odin.utils.network.hypixelapi.RequestUtils.getUuid
import com.odtheking.odin.features.Module
import kotlinx.coroutines.launch
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.kumajunk.libleaddon.commands.addonCommand
import net.kumajunk.libleaddon.commands.profileViewerCommand
import net.kumajunk.libleaddon.features.impl.boss.*
import net.kumajunk.libleaddon.features.impl.dungeon.*
import net.kumajunk.libleaddon.features.impl.render.HideArmor
import net.kumajunk.libleaddon.features.impl.render.LibleGUI
import net.kumajunk.libleaddon.features.impl.render.NoFire
import net.kumajunk.libleaddon.features.impl.render.NoHurtCam
import net.kumajunk.libleaddon.features.impl.render.RemoveGlow
import net.kumajunk.libleaddon.features.impl.skyblock.AutoRefill
import net.kumajunk.libleaddon.features.impl.skyblock.Soulflow
import java.util.*
import java.io.File
import java.nio.file.Files
import java.nio.file.StandardCopyOption

object LibleAddon : ClientModInitializer {

    var playerUUID: UUID? = null
    var playerName: String? = null
    
    // Register modules by adding to the list
    private val modules: List<Module> = listOf(
        // dungeon
        AutoPotionBag,
        BloodRushSplit,
        CalcLagLoss,
        ClassDupeNotifier,
        CryptReminder,
        LeapAnnounce,
        MaskTimer,
        ScoreMilestone,
        ShieldCooldown,
        StarMobHighlight,
        StatsViewer,
        WarpCooldown,
        WarpSuccessNotifier,
        TrueSplit,

        // boss
        CoreTime,
        CrushTimer,
        CrystalNotifier,
        DiamanteNotifier,
        DragPrio,
        HidePlayerOnLeap,
        I4Helper,
        I4Timer,
        PositionNotifier,
        Predev,
        PreEnterNotifier,
        PurplePad,
        SimonSaysTimer,
        StormKillTime,

        // render
        LibleGUI,
        HideArmor,
        NoFire,
        NoHurtCam,
        RemoveGlow,

        // skyblock
        AutoRefill,
        Soulflow
    )

    /**
     * This addon's own Click GUI, containing only this addon's modules.
     */
    val clickGUI: ClickGUI by lazy {
        ClickGUI(modules.groupBy { it.category }.map { (category, modules) ->
            val data = LibleGUI.panelSetting.getOrPut(category.name) { PanelData(category.x, category.y) }
            Panel(category, modules, data)
        })
    }

    /**
     * Module names used to end with "(LA)". The config is keyed by name, so rename the old entries to keep saved settings.
     */
    private fun migrateModuleNames() {
        try {
            val file = File(OdinMod.configFile, "addons/LibleAddon.json")
            if (!file.isFile) return
            val text = file.readText()
            val migrated = modules.fold(text) { json, module -> json.replace("\"${module.name}(LA)\"", "\"${module.name}\"") }
            if (migrated == text) return
            // Replace the file in one step so an interrupted write cannot truncate the config
            val temp = File(file.parentFile, "${file.name}.migrate.tmp")
            temp.writeText(migrated)
            Files.move(temp.toPath(), file.toPath(), StandardCopyOption.REPLACE_EXISTING)
        } catch (e: Exception) {
            println("[LA] Failed to migrate module names: ${e.message}")
        }
    }

    override fun onInitializeClient() {
        // Register commands by adding to the array
        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            arrayOf(addonCommand, profileViewerCommand).forEach { commodore -> commodore.register(dispatcher) }
        }

        // Register objects to event bus by adding to the list
        listOf(this).forEach { EventBus.subscribe(it) }

        migrateModuleNames()
        // Register modules with ModuleManager
        ModuleManager.registerModules(ModuleConfig("LibleAddon.json"), *modules.toTypedArray())

        val name = mc.user.name.takeIf { !it.matches(Regex("Player\\d{2,3}")) } ?: return
        scope.launch {
            getUuid(name)
                .onSuccess { uuid ->
                    playerUUID = uuid.id.toUUID()
                    playerName = name
                }
                .onFailure {
                    println("Failed to get UUID for $name: ${it.message}")
                }
        }
        Soulflow.updateSoulflowFromAPI()
        println("LibleAddon initialized!")
    }

    fun String.toUUID(): UUID {
        val dashed = if (this.contains("-")) {
            this
        } else {
            // 8-4-4-4-12 の位置にハイフンを挿入
            this.replaceFirst(
                "(\\p{XDigit}{8})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{4})(\\p{XDigit}{12})".toRegex(),
                "$1-$2-$3-$4-$5"
            )
        }
        return UUID.fromString(dashed)
    }
}
