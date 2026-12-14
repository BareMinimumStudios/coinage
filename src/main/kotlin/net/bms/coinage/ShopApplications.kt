package net.bms.coinage

import java.util.UUID
import net.minecraft.core.component.DataComponents
import net.minecraft.nbt.CompoundTag
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.entity.player.Player
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.Items
import net.minecraft.world.item.component.CustomData

// The paper carries a receipt. Only this shop's saved record identifies the signer.
internal class ShopApplications {
    private data class Signature(val name: String, val token: UUID)
    private val signed = linkedMapOf<UUID, Signature>()

    fun write(player: Player, shop: ShopEntity): Boolean {
        val paper = player.mainHandItem
        if (shop.owner == player.uuid || shop.staff[player.uuid] != null ||
            !ItemStack.isSameItemSameComponents(paper, ItemStack(Items.PAPER))) return false
        val name = player.name.string
        if (!name.matches(Regex("[a-zA-Z0-9_]{1,16}"))) return false
        if (signed.size >= 128 && player.uuid !in signed) {
            player.sendSystemMessage(Component.translatable("gui.coinage.contract_limit"))
            return true
        }
        val signature = Signature(name, UUID.randomUUID())
        val scroll = ItemStack(Items.PAPER)
        scroll.set(DataComponents.CUSTOM_NAME, Component.translatable("gui.coinage.application", name, shop.blockPos.toShortString()))
        scroll.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putString("coinage_signature", signature.token.toString())
        }))
        if (paper.count == 1) player.setItemInHand(InteractionHand.MAIN_HAND, scroll)
        else {
            val inventory = player.inventory
            val slot = (0 until 36).firstOrNull { inventory.getItem(it).isEmpty }
            if (slot == null) {
                player.sendSystemMessage(Component.translatable("gui.coinage.paper_space"))
                return true
            }
            paper.shrink(1)
            inventory.setItem(slot, scroll)
        }
        signed[player.uuid] = signature
        shop.setChanged()
        player.sendSystemMessage(Component.translatable("gui.coinage.hand_contract"))
        return true
    }

    fun read(stack: ItemStack): Pair<UUID, String>? {
        if (stack.item != Items.PAPER || stack.count != 1) return null
        val token = ShopEditorData.signature(stack)
        val entry = signed.entries.firstOrNull { it.value.token.toString() == token } ?: return null
        return entry.key to entry.value.name
    }

    fun consume(id: UUID, stack: ItemStack) {
        signed.remove(id)
        stack.shrink(1)
    }

    fun save() = signed.entries.joinToString(";") { (id, signature) -> "$id,${signature.name},${signature.token}" }

    fun load(data: String) {
        signed.clear()
        for (line in data.split(';').take(128)) {
            val parts = line.split(',')
            if (parts.size != 3) continue
            val id = runCatching { UUID.fromString(parts[0]) }.getOrNull() ?: continue
            val token = runCatching { UUID.fromString(parts[2]) }.getOrNull() ?: continue
            signed[id] = Signature(parts[1], token)
        }
    }
}
