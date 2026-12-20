package mc.jabifx.timelimiter.data

import com.google.gson.Gson
import kotlinx.serialization.*
import java.io.File
import java.time.*

@Serializable
data class ModConfig(
    val timezone: String = "UTC",
    val resetTime: String = "00:00",
    val dailyTime: Int = 10800,
    val maxHours: Int = 20,
    val barColor: String = "RED",
    val barStyle: String = "NOTCHED_10",
    val commandPrefix: String = "tl",
    val outOfTime: String = "§c¡Ya no te queda tiempo de juego por hoy!",
    val barFormat: String = "⌛ §fTiempo de juego: §l§b%HH%:%MM%:%SS%",
    val baseCommandMessage: String = "§f⏰ Reinicio diario a las §l§b%RESET_TIME%§f, queda §l§b%TIME_LEFT%",
    val checkCommandMessage: String = "§fJugador §l§b%PLAYER% §ftiene §l§b%TIME_LEFT% §fde tiempo restante.",
    val resetPlayerMessage: String = "§fTiempo reiniciado para §l§b%PLAYER%§f.",
    val resetAllMessage: String = "§fTiempo reiniciado para todos los jugadores.",
    val addTimeMessage: String = "§fSe añadieron §l§b%AMOUNT% §fsegundos a §l§b%PLAYER%§f.",
    val removeTimeMessage: String = "§cSe removieron %AMOUNT% segundos de %PLAYER%§f.",
    val pauseMessage: String = "§fJugador §l§b%PLAYER% §fha sido pausado.",
    val pauseAllMessage: String = "§fTodos los jugadores han sido pausados.",
    val resumeMessage: String = "§fJugador §l§b%PLAYER% §fha sido reanudado.",
    val resumeAllMessage: String = "§fTodos los jugadores han sido reanudados."
)

// cuando se entra y ya existe el jugador, cuando no tienes el mod cliente no te sale la bossbar

object ConfigManager {
    private val gson = Gson()
    private val file = File("config/TimeLimiter/config.json")
    var config: ModConfig = ModConfig()

    fun load() {
        if (!file.exists()) {
            file.parentFile.mkdirs()
            save()
        } else {
            file.reader().use { reader ->
                config = gson.fromJson(reader, ModConfig::class.java)
            }
        }
    }

    fun save() {
        file.writer().use { writer ->
            gson.toJson(config, writer)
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
