package mc.jabifx.timelimiter

import mc.jabifx.timelimiter.data.PlayerDataManager
import mc.jabifx.timelimiter.network.*
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.text.Text
import java.util.*

object ServerEvents {

    fun register() {
        PayloadTypeRegistry.playS2C().register(OpenGuiS2CPayload.ID, OpenGuiS2CPayload.CODEC)
        PayloadTypeRegistry.playC2S().register(RequestPlayersC2SPayload.ID, RequestPlayersC2SPayload.CODEC)
        PayloadTypeRegistry.playS2C().register(PlayersListS2CPayload.ID, PlayersListS2CPayload.CODEC)
        PayloadTypeRegistry.playC2S().register(CommandC2SPayload.ID, CommandC2SPayload.CODEC)

        ServerPlayConnectionEvents.JOIN.register { handler, _, _ ->
            val uuid: UUID = handler.player.uuid
            val data = PlayerDataManager.getOrCreate(uuid, handler.player.name.toString())

            PlayerDataManager.handleTimeCheck(handler.player, data)
        }

        ServerPlayConnectionEvents.DISCONNECT.register { _, _ ->
            PlayerDataManager.save()
        }

        ServerLifecycleEvents.SERVER_STOPPING.register {
            PlayerDataManager.save()
        }

        ServerPlayNetworking.registerGlobalReceiver(CommandC2SPayload.ID) { payload, context ->
            val sender = context.player()
            val action = payload.action
            val args = payload.args

            when (action.lowercase()) {
                "pauseall" -> {
                    PlayerDataManager.pauseAll()

                }

                "resumeall" -> {
                    PlayerDataManager.resumeAll()
                }

                "resetall" -> {
                    PlayerDataManager.resetAll()
                }

                "pause" -> {
                    PlayerDataManager.pause(UUID.fromString(args.getOrNull(0)))                }

                "resume" -> {
                    PlayerDataManager.resume(UUID.fromString(args.getOrNull(0)))
                }

                "reset" -> {
                    PlayerDataManager.resetPlayer(UUID.fromString(args.getOrNull(0)), Text.literal(args.getOrNull(1)))
                }

                "set" -> {
                    args.getOrNull(1)
                        ?.let { PlayerDataManager.setTime(UUID.fromString(args.getOrNull(0)), it.toLong()) }
                }

                else -> {
                    println("[SERVER] Acción desconocida: $action -> Args: $args")
                }
            }
            NetworkHandler.sendOpenGui(sender)
        }

        ServerPlayNetworking.registerGlobalReceiver(RequestPlayersC2SPayload.ID) { payload, context ->
            val dataMap = PlayerDataManager.all()

            val response = PlayersListS2CPayload(dataMap)
            ServerPlayNetworking.send(context.player(), response)
        }
    }
}
