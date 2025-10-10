package mc.jabifx.timelimiter.data

import java.util.*
import java.io.File
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import mc.jabifx.timelimiter.players.BossBarManager
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text

data class PlayerData(
    var remainingSeconds: Long,
    var paused: Boolean = false,
    var name: String
)

object PlayerDataManager {
    private val gson = Gson()
    private val file = File("config/TimeLimiter/players.json")

    private val playerData: MutableMap<UUID, PlayerData> = mutableMapOf()

    fun load() {
        if (!file.exists()) {
            file.parentFile.mkdirs()
            save()
            return
        }

        val type = object : TypeToken<MutableMap<UUID, PlayerData>>() {}.type
        file.reader().use {
            val loaded = gson.fromJson<MutableMap<UUID, PlayerData>>(it, type)
            playerData.clear()
            if (loaded != null) playerData.putAll(loaded)
        }
    }

    fun save() {
        file.writer().use {
            gson.toJson(playerData, it)
        }
    }

    fun setTime(uuid: UUID, timeSeconds: Long) {
        val data = playerData[uuid] ?: return
        data.remainingSeconds = timeSeconds.coerceAtLeast(0)
        save()
    }


    fun get(uuid: UUID): PlayerData? = playerData[uuid]

    fun getOrCreate(uuid: UUID, name: String): PlayerData {
        return playerData.getOrPut(uuid) {
            PlayerData(
                remainingSeconds = ConfigManager.config.dailyTime.toLong(),
                name = name
            )
        }
    }

    fun all(): Map<UUID, PlayerData> = playerData

    fun resetPlayer(uuid: UUID, name: Text) {
        val data = playerData.getOrPut(uuid) {
            PlayerData(ConfigManager.config.dailyTime.toLong(), name = name.toString())
        }
        data.remainingSeconds = ConfigManager.config.dailyTime.toLong()
        playerData[uuid] = data
        save()
    }

    fun resetAll() {
        for ((uuid, data) in playerData) {
            data.remainingSeconds = ConfigManager.config.dailyTime.toLong()
        }
        save()
    }

    fun addTime(uuid: UUID, name: Text, amount: Long) {
        val data = playerData.getOrPut(uuid) {
            PlayerData(ConfigManager.config.dailyTime.toLong(), name = name.toString())
        }
        data.remainingSeconds += amount
        if (data.remainingSeconds < 0) data.remainingSeconds = 0
        playerData[uuid] = data
        save()
    }

    fun removeTime(uuid: UUID, name: Text, amount: Long) {
        val data = playerData.getOrPut(uuid) {
            PlayerData(ConfigManager.config.dailyTime.toLong(), name = name.toString())
        }
        data.remainingSeconds -= amount
        if (data.remainingSeconds < 0) data.remainingSeconds = 0
        playerData[uuid] = data
        save()
    }


    fun handleTimeCheck(player: ServerPlayerEntity, data: PlayerData) {
        if (data.remainingSeconds <= 0L) {
            player.networkHandler.disconnect(Text.of(ConfigManager.config.outOfTime))
            BossBarManager.remove(player)
        }
        else {
            BossBarManager.update(
                player,
                data.remainingSeconds,
                ConfigManager.config.dailyTime.toLong()
            )
        }
    }

    fun pause(uuid: UUID) {
        val data = playerData[uuid] ?: return
        if (!data.paused) {
            data.paused = true
            playerData[uuid] = data
        }
    }

    fun resume(uuid: UUID) {
        val data = playerData[uuid] ?: return
        if (data.paused) {
            data.paused = false
            playerData[uuid] = data
        }
    }

    fun pauseAll() {
        for ((uuid, data) in playerData) {
            if (!data.paused) {
                data.paused = true
                playerData[uuid] = data
            }
        }
    }

    fun resumeAll() {
        for ((uuid, data) in playerData) {
            if (data.paused) {
                data.paused = false
                playerData[uuid] = data
            }
        }
    }

    fun getAllPlayerUuids(): Set<UUID> = playerData.keys

}
