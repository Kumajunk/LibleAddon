package net.kumajunk.libleaddon.utils

import com.google.gson.annotations.SerializedName
import com.odtheking.odin.features.impl.render.ClickGUIModule
import com.odtheking.odin.utils.network.WebUtils.fetchJson
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtIo
import kotlin.io.encoding.Base64
import kotlin.jvm.optionals.getOrNull

/**
 * Hypixelプロフィールのうち、Odinが公開していない項目を取得する
 */
object ProfileExtras {

    data class Profiles(val profiles: List<Profile>? = null)
    data class Profile(val members: Map<String, Member>? = null, val selected: Boolean = false)

    data class Member(
        @SerializedName("item_data") val itemData: ItemData? = null,
        val dungeons: Dungeons? = null,
        val inventory: Inventory? = null,
    )

    data class ItemData(val soulflow: Long = 0)
    data class Dungeons(@SerializedName("selected_dungeon_class") val selectedClass: String? = null)
    data class Inventory(@SerializedName("inv_armor") val armor: Contents? = null)
    data class Item(val name: String, val lore: List<String>)

    data class Contents(val data: String? = null) {
        fun items(): List<Item?> {
            if (data.isNullOrEmpty()) return emptyList()
            val nbt = NbtIo.readCompressed(Base64.decode(data).inputStream(), NbtAccounter.unlimitedHeap())
            val list = nbt.getList("i").getOrNull() ?: return emptyList()
            return list.indices.map { i ->
                val display = list.getCompound(i).getOrNull()
                    ?.getCompound("tag")?.getOrNull()
                    ?.getCompound("display")?.getOrNull() ?: return@map null
                Item(
                    display.getString("Name").getOrNull() ?: "",
                    display.getList("Lore").getOrNull()?.mapNotNull { it.asString().getOrNull() } ?: emptyList()
                )
            }
        }
    }

    suspend fun fetch(uuid: String): Result<Member?> =
        fetchJson<Profiles>("${ClickGUIModule.hypixelApiUrl}get/$uuid").map { data ->
            data.profiles?.find { it.selected }?.members?.get(uuid)
        }
}
