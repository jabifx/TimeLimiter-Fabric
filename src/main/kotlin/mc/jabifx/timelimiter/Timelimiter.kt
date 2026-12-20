package mc.jabifx.timelimiter

import mc.jabifx.timelimiter.commands.CommandHandler
import mc.jabifx.timelimiter.data.ConfigManager
import mc.jabifx.timelimiter.data.PlayerDataManager
import mc.jabifx.timelimiter.players.TickHandler
import net.fabricmc.api.ModInitializer


class Timelimiter : ModInitializer {

    override fun onInitialize() {
        ConfigManager.load()
        ConfigManager.save()
        PlayerDataManager.load()
        CommandHandler.register()
        ServerEvents.register()
        TickHandler.register()
    }
}
