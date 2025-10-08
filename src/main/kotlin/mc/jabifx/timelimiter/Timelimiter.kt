package mc.jabifx.timelimiter

import net.fabricmc.api.ModInitializer


class Timelimiter : ModInitializer {

    override fun onInitialize() {
        ConfigManager.load()
        PlayerDataManager.load()
        CommandHandler.register()
        ServerEvents.register()
        TickHandler.register()
    }
}