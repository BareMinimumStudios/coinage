package net.bms.coinage

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.util.UUID
import net.minecraft.ChatFormatting
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.server.MinecraftServer
import net.minecraft.server.level.ServerPlayer
import net.minecraft.world.InteractionHand
import net.minecraft.world.item.Item
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal class Contracts(private val changed: () -> Unit) {
    data class Signature(val name: String, val token: String, val remaining: Int)

    private val signatures = mutableMapOf<String, Signature>()

    fun snapshot() = signatures.toMap()

    fun restore(saved: Map<String, Signature>) {
        signatures.clear()
        signatures.putAll(saved)
    }

    // Keep one token per signer until the last outstanding contract has been hired.
    // Separate signing sessions stack, but copied items cannot increase the issued count.
    fun issue(id: UUID, name: String, count: Int): ItemStack {
        require(count in 1..16)
        val key = id.toString()
        val old = signatures[key]
        val signature = old?.copy(remaining = Math.addExact(old.remaining, count))
            ?: Signature(name, UUID.randomUUID().toString(), count)
        signatures[key] = signature
        changed()
        return ItemStack(CoinageItems.contract, count).apply {
            set(DataComponents.ITEM_NAME, Component.translatable("gui.coinage.contract_signed"))
            val signer = Component.literal(signature.name).withStyle(ChatFormatting.GOLD)
            set(DataComponents.LORE, menuLore(listOf(
                Component.translatable("gui.coinage.application", signer).withStyle(ChatFormatting.GRAY),
                Component.translatable("gui.coinage.hand_contract").withStyle(ChatFormatting.AQUA)
            )))
            set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
                putString("coinage_signature", "$key/${signature.token}")
            }))
        }
    }

    fun read(stack: ItemStack): Pair<UUID, String>? {
        if (stack.item !== CoinageItems.contract || stack.count !in 1..16) return null
        val token = ShopEditorData.signature(stack)
        val key = token.substringBefore('/')
        val signature = signatures[key] ?: return null
        if (token != "$key/${signature.token}") return null
        return UUID.fromString(key) to signature.name
    }

    fun consume(id: UUID, stack: ItemStack) {
        check(read(stack)?.first == id)
        val key = id.toString()
        val signature = signatures.getValue(key)
        if (signature.remaining == 1) signatures.remove(key)
        else signatures[key] = signature.copy(remaining = signature.remaining - 1)
        stack.shrink(1)
        changed()
    }

    companion object {
        private val signatureCodec: Codec<Signature> = RecordCodecBuilder.create { instance ->
            instance.group(
                Codec.STRING.fieldOf("name").forGetter(Signature::name),
                Codec.STRING.fieldOf("token").forGetter(Signature::token),
                Codec.intRange(1, Int.MAX_VALUE).fieldOf("remaining").forGetter(Signature::remaining)
            ).apply(instance, ::Signature)
        }
        val codec: Codec<Map<String, Signature>> = Codec.unboundedMap(Codec.STRING, signatureCodec)

        fun properties(properties: Item.Properties): Item.Properties = properties.stacksTo(16)
            .component(DataComponents.LORE, menuLore(listOf(
                Component.translatable("tooltip.coinage.contract").withStyle(ChatFormatting.AQUA),
                Component.translatable("tooltip.coinage.contract_stack").withStyle(ChatFormatting.GRAY)
            )))

        const val REVIEW = 104

        fun review(player: ServerPlayer, hand: InteractionHand): Boolean {
            val held = player.getItemInHand(hand)
            val commission = ShopEditorData.commission(held)
            if (commission.isNotEmpty()) return CommissionService.review(player, commission, held)
            val count = held.count
            if (!canSign(player, hand, count)) return false
            // A freshly crafted or handed-over stack must reach the client before the review.
            player.inventoryMenu.broadcastChanges()
            ShopEditing.send(player, ShopEditPayloads.Result(0, 0, REVIEW, hand.name, listOf(count.toLong())))
            return true
        }

        fun canSign(player: ServerPlayer, hand: InteractionHand, count: Int): Boolean {
            val stack = player.getItemInHand(hand)
            return player.isAlive && !player.isSpectator && player.containerMenu === player.inventoryMenu &&
                stack.item === CoinageItems.contract && count in 1..16 && stack.count == count &&
                !stack.has(DataComponents.CUSTOM_DATA)
        }

        fun sign(player: ServerPlayer, hand: InteractionHand, count: Int): Boolean {
            if (!canSign(player, hand, count)) {
                player.sendSystemMessage(Component.translatable("gui.coinage.sign_changed"))
                return false
            }
            val server: MinecraftServer? = player.level().server
            val registry = PurseLedger.get(server ?: return false).contracts
            player.setItemInHand(hand, registry.issue(player.uuid, player.name.string, count))
            player.sendSystemMessage(Component.translatable("gui.coinage.hand_contract"))
            return true
        }
    }
}
