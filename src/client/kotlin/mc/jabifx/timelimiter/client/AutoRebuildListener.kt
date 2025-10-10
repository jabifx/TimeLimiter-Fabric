package mc.jabifx.timelimiter.client

import mc.jabifx.timelimiter.client.ui.PlayerManagerScreen
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import java.util.*

private var lastKnownPlayers: Set<UUID> = emptySet()

fun registerAutoRebuildListener() {
    ClientTickEvents.END_CLIENT_TICK.register(ClientTickEvents.EndTick { client ->
        if (client.currentScreen is PlayerManagerScreen) {
            val current = client.networkHandler?.playerList?.map { it.profile.id }?.toSet() ?: emptySet()

            if (current != lastKnownPlayers) {
                lastKnownPlayers = current
                (client.currentScreen as PlayerManagerScreen).rebuildUI()
            }
        } else {
            lastKnownPlayers = emptySet()
        }
    })
}
