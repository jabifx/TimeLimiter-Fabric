package mc.jabifx.timelimiter.network

import mc.jabifx.timelimiter.data.PlayerData
import net.minecraft.network.RegistryByteBuf
import net.minecraft.network.codec.PacketCodec
import net.minecraft.network.packet.CustomPayload
import net.minecraft.util.Identifier
import java.util.*

data class PlayersListS2CPayload(val players: Map<UUID, PlayerData>) : CustomPayload {
    companion object {
        val ID = CustomPayload.Id<PlayersListS2CPayload>(Identifier.of("timelimiter", "players_list"))

        val CODEC: PacketCodec<RegistryByteBuf, PlayersListS2CPayload> = PacketCodec.ofStatic(
            { buf: RegistryByteBuf, value: PlayersListS2CPayload ->
                buf.writeCollection(value.players.entries) { b, entry ->
                    b.writeUuid(entry.key)
                    b.writeString(entry.value.name ?: "Unknown")
                    b.writeLong(entry.value.remainingSeconds)
                    b.writeBoolean(entry.value.paused)
                }
            },
            { buf: RegistryByteBuf ->
                PlayersListS2CPayload(
                    buf.readList {
                        val uuid = it.readUuid()
                        val name = it.readString()
                        val seconds = it.readLong()
                        val paused = it.readBoolean()
                        uuid to PlayerData(seconds, paused, name)
                    }.toMap()
                )
            }
        )
    }

    override fun getId() = ID
}
