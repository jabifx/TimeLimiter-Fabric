package mc.jabifx.timelimiter.client

import mc.jabifx.timelimiter.client.ui.PlayerManagerScreen
import mc.jabifx.timelimiter.network.CommandC2SPayload
import mc.jabifx.timelimiter.network.OpenGuiS2CPayload
import mc.jabifx.timelimiter.data.PlayerData
import mc.jabifx.timelimiter.network.PlayersListS2CPayload
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
import net.minecraft.client.MinecraftClient
import java.util.*


object TimelimiterClient : ClientModInitializer {
    override fun onInitializeClient() {
        registerAutoRebuildListener()

        ClientPlayNetworking.registerGlobalReceiver(OpenGuiS2CPayload.ID) { _, _ ->
            val mc = MinecraftClient.getInstance()
            mc.execute { mc.setScreen(PlayerManagerScreen()) }
        }

        ClientPlayNetworking.registerGlobalReceiver(PlayersListS2CPayload.ID) { payload, _ ->
            val players = payload.players

            val mc = MinecraftClient.getInstance()
            mc.execute {
                ClientPlayerDataStore.players = players

                if (mc.currentScreen is PlayerManagerScreen) {
                    (mc.currentScreen as PlayerManagerScreen).rebuildUI()
                }
                else {
                    mc.setScreen(PlayerManagerScreen())
                }
            }
        }

    }

    fun sendCommand(action: String, vararg args: String) {
        ClientPlayNetworking.send(CommandC2SPayload(action, args.toList()))
    }
}

object ClientPlayerDataStore {
    var players: Map<UUID, PlayerData> = emptyMap()
}
