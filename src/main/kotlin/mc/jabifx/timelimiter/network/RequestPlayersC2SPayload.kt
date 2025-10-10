package mc.jabifx.timelimiter.network

import net.minecraft.network.RegistryByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.packet.CustomPayload
import net.minecraft.util.Identifier

class RequestPlayersC2SPayload : CustomPayload {
    companion object {
        val ID = CustomPayload.Id<RequestPlayersC2SPayload>(Identifier.of("timelimiter", "request_players"))
        val CODEC: PacketCodec<RegistryByteBuf, RequestPlayersC2SPayload> =
            PacketCodec.ofStatic(
                { _: RegistryByteBuf, _: RequestPlayersC2SPayload -> /* nothing to write */ },
                { _: RegistryByteBuf -> RequestPlayersC2SPayload() }
            )
    }

    override fun getId() = ID
}
