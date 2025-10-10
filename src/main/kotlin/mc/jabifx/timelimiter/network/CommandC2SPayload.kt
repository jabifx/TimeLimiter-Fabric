package mc.jabifx.timelimiter.network

import net.minecraft.network.RegistryByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.packet.CustomPayload
import net.minecraft.util.Identifier

data class CommandC2SPayload(
    val action: String,
    val args: List<String>
) : CustomPayload {
    companion object {
        val ID = CustomPayload.Id<CommandC2SPayload>(Identifier.of("timelimiter", "command"))

        val CODEC: PacketCodec<RegistryByteBuf, CommandC2SPayload> = PacketCodec.ofStatic(
            { buf: RegistryByteBuf, value: CommandC2SPayload ->
                buf.writeString(value.action)
                buf.writeCollection(value.args) { b, arg -> b.writeString(arg) }
            },
            { buf: RegistryByteBuf ->
                val action = buf.readString()
                val args = buf.readList { it.readString() }
                CommandC2SPayload(action, args)
            }
        )
    }

    override fun getId() = ID
}
