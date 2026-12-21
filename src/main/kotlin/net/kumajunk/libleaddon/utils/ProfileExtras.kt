package net.kumajunk.libleaddon.utils

import com.google.gson.annotations.SerializedName
import com.odtheking.odin.features.impl.render.ClickGUIModule
import com.odtheking.odin.utils.network.WebUtils.fetchJson
import com.odtheking.odin.utils.network.WebUtils.fetchString
import com.odtheking.odin.utils.network.WebUtils.gson
import com.odtheking.odin.utils.network.hypixelapi.HypixelData
import net.minecraft.nbt.NbtAccounter
import net.minecraft.nbt.NbtIo
import java.util.concurrent.ConcurrentHashMap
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

    data class Stats(val member: HypixelData.MemberData, val extras: Member?)

    private const val CACHE_MS = 5 * 60_000L
    private val statsCache = ConcurrentHashMap<String, Pair<Long, Stats>>()

    private fun url(uuid: String) = "${ClickGUIModule.hypixelApiUrl}get/$uuid"
    private fun Profiles.member(uuid: String) = profiles?.find { it.selected }?.members?.get(uuid)

    suspend fun fetch(uuid: String): Result<Member?> = fetchJson<Profiles>(url(uuid)).map { it.member(uuid) }

    /**
     * Odinのデータと追加項目を1回の取得でまとめて読む。OdinのgetProfileは10分間古い結果を返すため使わない
     * @return プロフィールが無ければnull
     */
    suspend fun fetchStats(uuid: String): Result<Stats?> {
        statsCache.values.removeIf { (time, _) -> System.currentTimeMillis() - time >= CACHE_MS }
        statsCache[uuid]?.let { (_, stats) -> return Result.success(stats) }

        return fetchString(url(uuid)).mapCatching { json ->
            val data = gson.fromJson(json, HypixelData.ProfilesData::class.java)
            data.cause?.let { throw Exception("Failed to get hypixel data: $it") }
            val member = data.profiles.find { it.selected }?.members?.get(uuid) ?: return@mapCatching null
            val extras = runCatching { gson.fromJson(json, Profiles::class.java).member(uuid) }.getOrNull()
            Stats(member, extras).also { statsCache[uuid] = System.currentTimeMillis() to it }
        }
    }
}
