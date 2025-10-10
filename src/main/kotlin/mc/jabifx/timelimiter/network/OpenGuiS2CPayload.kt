package mc.jabifx.timelimiter.network

import net.minecraft.network.RegistryByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.packet.CustomPayload
import net.minecraft.util.Identifier

class OpenGuiS2CPayload : CustomPayload {
    companion object {
        val IDENT: Identifier = Identifier.of("timelimiter", "open_gui")
        val ID: CustomPayload.Id<OpenGuiS2CPayload> = CustomPayload.Id(IDENT)

        val CODEC: PacketCodec<RegistryByteBuf, OpenGuiS2CPayload> =
            PacketCodec.ofStatic(
                { buf: RegistryByteBuf, payload: OpenGuiS2CPayload ->
                    // nothing to write
                },
                { buf: RegistryByteBuf ->
                    OpenGuiS2CPayload()
                }
            )
    }

    override fun getId(): CustomPayload.Id<out CustomPayload> = ID
}
