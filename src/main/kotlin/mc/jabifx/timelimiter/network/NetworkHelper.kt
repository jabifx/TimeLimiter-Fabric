package mc.jabifx.timelimiter.network

import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking
import net.minecraft.server.network.ServerPlayerEntity

object NetworkHandler {
    fun sendOpenGui(player: ServerPlayerEntity) {
        if (ServerPlayNetworking.canSend(player, OpenGuiS2CPayload.ID)) ServerPlayNetworking.send(player, OpenGuiS2CPayload())
        else player.sendMessage(net.minecraft.text.Text.literal("sapo"), false)
    }
}
