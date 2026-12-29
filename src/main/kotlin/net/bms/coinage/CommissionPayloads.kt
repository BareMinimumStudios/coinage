package net.bms.coinage

import java.util.UUID
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload

internal enum class CommissionAction {
    HISTORY, FUND, ACCEPT, DECLINE, DELIVER, COLLECT, CANCEL, REFUND
}

internal data class CommissionRequest(
    val action: CommissionAction,
    val id: UUID = UUID(0, 0),
    val progress: Int = 0,
    val itemId: Int = -1,
    val slot: Int = -1,
    val quantity: Int = 1,
    val price: Long = 0,
    val hours: Int = 0,
    val offhand: Boolean = false
) : CustomPacketPayload {
    override fun type() = ShopEditPayloads.COMMISSION

    companion object : StreamCodec<RegistryFriendlyByteBuf, CommissionRequest> {
        override fun decode(buffer: RegistryFriendlyByteBuf) = with(buffer) {
            CommissionRequest(readEnum(CommissionAction::class.java), readUUID(), readVarInt(), readVarInt(),
                readVarInt(), readVarInt(), readVarLong(), readVarInt(), readBoolean())
        }

        override fun encode(buffer: RegistryFriendlyByteBuf, value: CommissionRequest) {
            with(buffer) {
                writeEnum(value.action)
                writeUUID(value.id)
                writeVarInt(value.progress)
                writeVarInt(value.itemId)
                writeVarInt(value.slot)
                writeVarInt(value.quantity)
                writeVarLong(value.price)
                writeVarInt(value.hours)
                writeBoolean(value.offhand)
            }
        }
    }
}

internal data class CommissionPage(
    val order: Commission?,
    val page: Int = 0,
    val pages: Int = 0,
    val notice: String = ""
) : CustomPacketPayload {
    override fun type() = ShopEditPayloads.COMMISSION_PAGE

    companion object : StreamCodec<RegistryFriendlyByteBuf, CommissionPage> {
        private val codec = ByteBufCodecs.fromCodecWithRegistries(Commission.codec)
        override fun decode(buffer: RegistryFriendlyByteBuf) = CommissionPage(
            if (buffer.readBoolean()) codec.decode(buffer) else null,
            buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(32)
        )

        override fun encode(buffer: RegistryFriendlyByteBuf, value: CommissionPage) {
            buffer.writeBoolean(value.order != null)
            value.order?.let { codec.encode(buffer, it) }
            buffer.writeVarInt(value.page)
            buffer.writeVarInt(value.pages)
            buffer.writeUtf(value.notice, 32)
        }
    }
}
