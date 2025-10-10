package mc.jabifx.timelimiter.players

import mc.jabifx.timelimiter.data.ConfigManager
import mc.jabifx.timelimiter.data.PlayerDataManager
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents
import java.time.ZonedDateTime

object TickHandler {
    private var tickCounter = 0
    private var nextResetTime: ZonedDateTime? = null

    fun register() {
        nextResetTime = ConfigManager.getNextResetTime()

        ServerTickEvents.START_SERVER_TICK.register { server ->
            if (++tickCounter < 20) return@register
            tickCounter = 0

            checkResetTime()

            for (player in server.playerManager.playerList) {
                val uuid = player.uuid
                val data = PlayerDataManager.getOrCreate(uuid, player.name.toString())

                if (data.paused) continue
                if (data.remainingSeconds > 0)  data.remainingSeconds--

                PlayerDataManager.handleTimeCheck(player, data)
            }
        }
    }

    private fun checkResetTime() {
        val now = ZonedDateTime.now(java.time.ZoneId.of(ConfigManager.config.timezone))
        if (nextResetTime != null && now.isAfter(nextResetTime)) {

            for ((_, data) in PlayerDataManager.all()) {
                val newTime = data.remainingSeconds + ConfigManager.config.dailyTime.toLong()
                data.remainingSeconds = newTime.coerceAtMost(ConfigManager.config.maxHours * 3600L  )
            }

            PlayerDataManager.save()
            nextResetTime = ConfigManager.getNextResetTime()
        }
    }
}
