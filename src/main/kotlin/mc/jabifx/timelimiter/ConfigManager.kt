package mc.jabifx.timelimiter

import java.nio.file.*
import kotlinx.serialization.*
import kotlinx.serialization.json.*
import java.time.*

@Serializable
data class ModConfig(
    val timezone: String = "UTC",
    val resetTime: String = "00:00",
    val dailyTime: Int = 10800,
    val barColor: String = "RED",
    val barStyle: String = "NOTCHED_10",
    val commandPrefix: String = "tl",
    val outOfTime: String = "§c¡Ya no te queda tiempo de juego por hoy!",
    val barFormat: String = "💀 §fTiempo de juego: §e%HH%:%MM%:%SS%",
    val baseCommandMessage: String = "§f⏰ Reinicio diario a las §e%RESET_TIME%§f, queda §e%TIME_LEFT%",
    val checkCommandMessage: String = "§fJugador §e%PLAYER% §ftiene §e%TIME_LEFT% §bde tiempo restante.",
    val resetPlayerMessage: String = "§fTiempo reiniciado para §e%PLAYER%§f.",
    val resetAllMessage: String = "§fTiempo reiniciado para §e todos los jugadores§f.",
    val addTimeMessage: String = "§fSe añadieron §e%AMOUNT% §fsegundos a §e%PLAYER%§f.",
    val removeTimeMessage: String = "§cSe removieron §e%AMOUNT% §fsegundos de §e%PLAYER%§f.",
    val pauseMessage: String = "§fJugador §e%PLAYER% §fha sido pausado.",
    val pauseAllMessage: String = "§fTodos los jugadores han sido pausados.",
    val resumeMessage: String = "§fJugador §e%PLAYER% §fha sido reanudado.",
    val resumeAllMessage: String = "§fTodos los jugadores han sido reanudados."
)

object ConfigManager {
    private val configPath = Paths.get("config/TimeLimiter/config.json")
    var config: ModConfig = ModConfig()

    fun load() {
        if (Files.exists(configPath)) {
            val text = Files.readString(configPath)
            config = Json.decodeFromString(text)
        }
        else {
            Files.createDirectories(configPath.parent)
            Files.writeString(configPath, Json.encodeToString(config))
        }
    }

    fun getNextResetTime(): ZonedDateTime {
        val zone = ZoneId.of(config.timezone)
        val now = ZonedDateTime.now(zone)
        val (hour, minute) = config.resetTime.split(":").map { it.toInt() }
        var reset = now.withHour(hour).withMinute(minute).withSecond(0).withNano(0)
        if (reset.isBefore(now)) reset = reset.plusDays(1)
        return reset
    }
}
