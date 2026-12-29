package net.bms.coinage

import net.minecraft.network.RegistryFriendlyByteBuf
import net.minecraft.network.codec.StreamCodec
import net.minecraft.network.protocol.common.custom.CustomPacketPayload
import net.minecraft.resources.ResourceLocation

internal object ShopEditPayloads {
    const val MAX_EXPRESSION = 256
    val EDIT = CustomPacketPayload.Type<Edit>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "shop_edit"))
    val RESULT = CustomPacketPayload.Type<Result>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "shop_edit_result"))
    val COMMISSION = CustomPacketPayload.Type<CommissionRequest>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "commission"))
    val COMMISSION_PAGE = CustomPacketPayload.Type<CommissionPage>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "commission_page"))
    var receiveCommission: (CommissionPage) -> Unit = {}
    var sendCommission: (CommissionRequest) -> Unit = {}
    var commissionsAvailable: () -> Boolean = { false }
    var receive: (Result) -> Unit = {}
    val EDIT_CODEC = object : StreamCodec<RegistryFriendlyByteBuf, Edit> {
        override fun decode(buffer: RegistryFriendlyByteBuf) = Edit(buffer.readVarInt(), buffer.readVarInt(),
            buffer.readVarInt(), buffer.readUtf(MAX_EXPRESSION), buffer.readBoolean(), buffer.readBoolean(),
            buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt())
        override fun encode(buffer: RegistryFriendlyByteBuf, value: Edit) {
            buffer.writeVarInt(value.containerId)
            buffer.writeVarInt(value.requestId)
            buffer.writeVarInt(value.offerNumber)
            buffer.writeUtf(value.expression, MAX_EXPRESSION)
            buffer.writeBoolean(value.useExisting)
            buffer.writeBoolean(value.removing)
            buffer.writeVarInt(value.productSlot)
            buffer.writeVarInt(value.paymentSlot)
            buffer.writeVarInt(value.quantity)
        }
    }
    val RESULT_CODEC = object : StreamCodec<RegistryFriendlyByteBuf, Result> {
        override fun decode(buffer: RegistryFriendlyByteBuf) = Result(buffer.readVarInt(), buffer.readVarInt(),
            buffer.readVarInt(), buffer.readUtf(128), List(buffer.readVarInt().also { require(it in 0..20) }) { buffer.readLong() })
        override fun encode(buffer: RegistryFriendlyByteBuf, value: Result) {
            buffer.writeVarInt(value.containerId)
            buffer.writeVarInt(value.requestId)
            buffer.writeVarInt(value.code)
            buffer.writeUtf(value.text, 128)
            buffer.writeVarInt(value.values.size)
            value.values.forEach { buffer.writeLong(it) }
        }
    }
    data class Edit(val containerId: Int, val requestId: Int, val offerNumber: Int,
        val expression: String, val useExisting: Boolean, val removing: Boolean = false,
        val productSlot: Int = -1, val paymentSlot: Int = -1, val quantity: Int = 1
    ) : CustomPacketPayload { override fun type() = EDIT }
    data class Result(val containerId: Int, val requestId: Int, val code: Int,
        val text: String = "", val values: List<Long> = emptyList()
    ) : CustomPacketPayload { override fun type() = RESULT }
}
