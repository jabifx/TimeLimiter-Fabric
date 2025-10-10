package mc.jabifx.timelimiter.players

import mc.jabifx.timelimiter.Formatter
import mc.jabifx.timelimiter.data.ConfigManager
import net.minecraft.entity.boss.BossBar
import net.minecraft.entity.boss.ServerBossBar
import net.minecraft.server.network.ServerPlayerEntity
import net.minecraft.text.Text
import java.util.*

object BossBarManager {
    private val bossbars = mutableMapOf<UUID, ServerBossBar>()

    private fun createOrGet(player: ServerPlayerEntity): ServerBossBar {
        val color = runCatching { BossBar.Color.valueOf(ConfigManager.config.barColor.uppercase()) }
            .getOrDefault(BossBar.Color.BLUE)

        val style = runCatching { BossBar.Style.valueOf(ConfigManager.config.barStyle.uppercase()) }
            .getOrDefault(BossBar.Style.PROGRESS)

        return bossbars.getOrPut(player.uuid) {
            val bar = ServerBossBar(
                Text.of("Tiempo de juego restante"),
                color,
                style
            )
            bar.addPlayer(player)
            bar.percent = 1.0f
            bar.isVisible = true
            bar
        }
    }

    fun update(player: ServerPlayerEntity, remaining: Long, total: Long) {
        val bar = createOrGet(player)
        val percent = (remaining.toDouble() / total.toDouble()).coerceIn(0.0, 1.0)
        bar.percent = percent.toFloat()

        val formattedText = Formatter.formatTime(
            ConfigManager.config.barFormat,
            remaining
        )

        bar.name = Text.of(formattedText)
    }

    fun remove(player: ServerPlayerEntity) {
        bossbars.remove(player.uuid)?.clearPlayers()
    }
}
