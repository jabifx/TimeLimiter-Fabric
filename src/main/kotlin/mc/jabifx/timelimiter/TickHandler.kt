package mc.jabifx.timelimiter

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
                val data = PlayerDataManager.getOrCreate(uuid)

                if (data.paused) continue // mensaje custom de pausado?

                // ⏳ Reducir tiempo normal
                if (data.remainingSeconds > 0) {
                    data.remainingSeconds--
                    PlayerDataManager.set(uuid, data)
                }

                PlayerDataManager.handleTimeCheck(player, data)
            }
        }

    }

    private fun checkResetTime() {
        val now = ZonedDateTime.now(java.time.ZoneId.of(ConfigManager.config.timezone))
        if (nextResetTime != null && now.isAfter(nextResetTime)) {

            for ((uuid, data) in PlayerDataManager.all()) {
                data.remainingSeconds = ConfigManager.config.dailyTime.toLong()
                PlayerDataManager.set(uuid, data)
            }

            PlayerDataManager.save()
            nextResetTime = ConfigManager.getNextResetTime()
        }
    }
}
