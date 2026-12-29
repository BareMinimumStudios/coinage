package net.bms.coinage

import java.util.UUID
import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.ByteBufCodecs
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.world.item.ItemStack

internal enum class CommissionAction {
    HISTORY, FUND, ACCEPT, DECLINE, DELIVER, COLLECT, CANCEL, REFUND, PREVIEW, NICKNAME, REISSUE
}

internal data class CommissionRequest(
    val action: CommissionAction,
    val id: UUID = UUID(0, 0),
    val progress: Int = 0,
    val itemId: Int = -1,
    val slot: Int = -1,
    val quantity: Int = 1,
    val price: Long = 0,
    val seconds: Int = 0,
    val offhand: Boolean = false,
    val terms: OrderTerms = OrderTerms(),
    val identity: OrderIdentity = OrderIdentity.ACCOUNT,
    val alias: String = "",
    val tab: OrderTab? = null,
    val preview: Long = 0,
    val selection: Long = 0,
    val recipient: String = ""
) : CustomPacketPayload {
    override fun type() = ShopEditPayloads.COMMISSION

    companion object : StreamCodec<RegistryFriendlyByteBuf, CommissionRequest> {
        override fun decode(buffer: RegistryFriendlyByteBuf) = with(buffer) {
            val action = CommissionAction.entries[readVarInt()]
            val request = CommissionRequest(action, readUUID(), readVarInt())
            when (action) {
                CommissionAction.HISTORY -> request.copy(tab = OrderTab.entries.getOrNull(readVarInt()))
                CommissionAction.DELIVER -> request.copy(quantity = readVarInt(), preview = readLong(), selection = readLong())
                CommissionAction.FUND, CommissionAction.ACCEPT -> {
                    val signed = request.copy(identity = OrderIdentity.entries[readVarInt()], alias = readUtf(33))
                    if (action == CommissionAction.ACCEPT) signed else signed.copy(
                        itemId = readVarInt(), slot = readVarInt(), quantity = readVarInt(), price = readVarLong(),
                        seconds = readVarInt(), offhand = readBoolean(),
                        terms = OrderTerms(MatchMode.entries[readVarInt()], readVarInt(), readUtf(128),
                            readUtf(32), readUtf(32), readUtf(120), buildMap {
                                repeat(readVarInt().also { require(it in 0..5) }) {
                                    require(put(readUtf(12), readUtf(80)) == null)
                                }
                            }), recipient = readUtf(16)
                    )
                }
                else -> request
            }
        }

        override fun encode(buffer: RegistryFriendlyByteBuf, value: CommissionRequest) {
            with(buffer) {
                writeVarInt(value.action.ordinal)
                writeUUID(value.id)
                writeVarInt(value.progress)
                when (value.action) {
                    CommissionAction.HISTORY -> writeVarInt(value.tab?.ordinal ?: -1)
                    CommissionAction.DELIVER -> {
                        writeVarInt(value.quantity)
                        writeLong(value.preview)
                        writeLong(value.selection)
                    }
                    CommissionAction.FUND, CommissionAction.ACCEPT -> {
                        writeVarInt(value.identity.ordinal)
                        writeUtf(value.alias, 33)
                        if (value.action == CommissionAction.ACCEPT) return
                        writeVarInt(value.itemId)
                        writeVarInt(value.slot)
                        writeVarInt(value.quantity)
                        writeVarLong(value.price)
                        writeVarInt(value.seconds)
                        writeBoolean(value.offhand)
                        writeVarInt(value.terms.mode.ordinal)
                        writeVarInt(value.terms.durability)
                        writeUtf(value.terms.enchantments, 128)
                        writeUtf(value.terms.name, 32)
                        writeUtf(value.terms.title, 32)
                        writeUtf(value.terms.notes, 120)
                        writeVarInt(value.terms.craft.size)
                        value.terms.craft.forEach { (key, rule) ->
                            writeUtf(key, 12)
                            writeUtf(rule, 80)
                        }
                        writeUtf(value.recipient, 16)
                    }
                    else -> Unit
                }
            }
        }
    }
}

internal data class CommissionPage(
    val order: Commission?,
    val page: Int = 0,
    val pages: Int = 0,
    val notice: String = "",
    val tab: OrderTab? = null,
    val preview: Long = 0,
    val stacks: List<ItemStack> = emptyList(),
    val serverTime: Long = System.currentTimeMillis(),
    val nickname: String? = null
) : CustomPacketPayload {
    override fun type() = ShopEditPayloads.COMMISSION_PAGE

    companion object : StreamCodec<RegistryFriendlyByteBuf, CommissionPage> {
        private val codec = ByteBufCodecs.fromCodecWithRegistries(Commission.codec)
        override fun decode(buffer: RegistryFriendlyByteBuf) = CommissionPage(
            if (buffer.readBoolean()) codec.decode(buffer) else null,
            buffer.readVarInt(), buffer.readVarInt(), buffer.readUtf(32),
            OrderTab.entries.getOrNull(buffer.readVarInt()), buffer.readLong(),
            List(buffer.readVarInt().also { require(it in 0..36) }) { ItemStack.STREAM_CODEC.decode(buffer) },
            buffer.readLong(), if (buffer.readBoolean()) buffer.readUtf(33) else null
        )

        override fun encode(buffer: RegistryFriendlyByteBuf, value: CommissionPage) {
            buffer.writeBoolean(value.order != null)
            value.order?.let { codec.encode(buffer, it) }
            buffer.writeVarInt(value.page)
            buffer.writeVarInt(value.pages)
            buffer.writeUtf(value.notice, 32)
            buffer.writeVarInt(value.tab?.ordinal ?: -1)
            buffer.writeLong(value.preview)
            buffer.writeVarInt(value.stacks.size)
            value.stacks.forEach { ItemStack.STREAM_CODEC.encode(buffer, it) }
            buffer.writeLong(value.serverTime)
            buffer.writeBoolean(value.nickname != null)
            value.nickname?.let { buffer.writeUtf(it, 33) }
        }
    }
}
