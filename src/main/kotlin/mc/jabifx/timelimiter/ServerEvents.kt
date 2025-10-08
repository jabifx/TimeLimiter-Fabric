package mc.jabifx.timelimiter

import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents
import java.util.*

object ServerEvents {

    fun register() {
        ServerPlayConnectionEvents.JOIN.register { handler, _, _ ->
            val uuid: UUID = handler.player.uuid
            val data = PlayerDataManager.getOrCreate(uuid)

            PlayerDataManager.handleTimeCheck(handler.player, data)
        }

        ServerPlayConnectionEvents.DISCONNECT.register { _, _ ->
            PlayerDataManager.save()
        }

        ServerLifecycleEvents.SERVER_STOPPING.register {
            PlayerDataManager.save()
        }
    }
}
