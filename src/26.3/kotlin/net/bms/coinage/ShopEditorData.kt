package net.bms.coinage

import net.minecraft.core.component.DataComponents
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.nbt.CompoundTag
import net.minecraft.world.item.ItemStack
import net.minecraft.world.item.component.CustomData

internal object ShopEditorData {
    private fun data(stack: ItemStack) = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag()

    fun markMenu(stack: ItemStack, canManage: Boolean, next: Int, pawnShop: Boolean, stockView: Boolean) {
        val tag = CompoundTag()
        tag.putBoolean("coinage_shop", true)
        tag.putBoolean("coinage_manage", canManage)
        tag.putInt("coinage_next_offer", next)
        if (pawnShop) tag.putBoolean("coinage_pawn_shop", true)
        if (stockView) tag.putBoolean("coinage_stock_view", true)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun markPanel(stack: ItemStack, panel: ShopPanel) {
        val tag = data(stack).apply {
            putInt("layout", panel.presentation.packed())
            putInt("featured", panel.presentation.featured)
            putBoolean("owner", panel.owner)
            putInt("role", panel.role?.ordinal ?: -1)
            putBoolean("pending", panel.pending)
            putString("employee", panel.name)
            putInt("job", panel.job.ordinal)
            putInt("status", panel.status)
            putLong("counter", panel.position)
            putInt("choices", panel.choices)
            putInt("wage", panel.pay.wage)
            putInt("percent", panel.pay.percent)
            putBoolean("payroll", panel.payroll)
            putBoolean("operator", panel.operator)
            putBoolean("approved", panel.approved)
            putBoolean("enabled", panel.enabled)
            putLong("resetMinutes", panel.resetMinutes)
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun panel(stack: ItemStack) = data(stack).let {
        ShopPanel(
            ShopPresentation.unpack(it.getIntOr("layout", 0), it.getIntOr("featured", 0)),
            it.getBooleanOr("owner", false), ShopRole.entries.getOrNull(it.getIntOr("role", 0)),
            it.getBooleanOr("pending", false), it.getStringOr("employee", ""),
            ShopRole.entries.getOrNull(it.getIntOr("job", 0)) ?: ShopRole.CLERK,
            it.getIntOr("status", 0), it.getLongOr("counter", 0L), it.getIntOr("choices", 0),
            PayTerms(it.getIntOr("wage", 0), it.getIntOr("percent", 0)), it.getBooleanOr("payroll", false),
            it.getBooleanOr("operator", false), it.getBooleanOr("approved", false), it.getBooleanOr("enabled", false), it.getLongOr("resetMinutes", 0L)
        )
    }

    fun commission(stack: ItemStack) = data(stack).getStringOr("coinage_commission", "")
    fun signature(stack: ItemStack) = data(stack).getStringOr("coinage_signature", "")

    fun markRegister(stack: ItemStack) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data(stack).apply { putBoolean("register_items", true) }))
    }

    fun hasPayments(stack: ItemStack) = data(stack).contains("register_items")

    fun markPayment(stack: ItemStack, payment: ItemStack) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(data(stack).apply {
            if (payment.item is MoneyBagItem) putLong("payment_bag_value", MoneyBagItem.value(payment))
            else remove("payment_bag_value")
            putInt("payment_icon", BuiltInRegistries.ITEM.getId(payment.item))
            putString("item_payment", payment.hoverName.string.take(96))
        }))
    }

    fun paymentIcon(stack: ItemStack): ItemStack {
        val id = data(stack).getIntOr("payment_icon", 0)
        val item = BuiltInRegistries.ITEM.byId(id) ?: return ItemStack.EMPTY
        if (item is MoneyBagItem) {
            val value = data(stack).getLongOr("payment_bag_value", 0)
            if (value > 0) return MoneyBagItem.create(value)
        }
        return ItemStack(item)
    }

    fun paymentName(stack: ItemStack) = data(stack).getStringOr("item_payment", "").takeIf { it.isNotBlank() }

    fun markOwnerControls(stack: ItemStack, automation: Boolean, coins: Long) {
        val tag = data(stack).apply {
            putBoolean("coinage_automation", automation)
            putLong("coinage_stored", coins)
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun isAutomationEnabled(stack: ItemStack): Boolean = data(stack).getBooleanOr("coinage_automation", false)
    fun storedCoins(stack: ItemStack): Long = data(stack).getLongOr("coinage_stored", 0L)

    fun markOrderPreview(stack: ItemStack, units: Int, total: Long, quantitySlot: Int) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putInt("coinage_units", units)
            putLong("coinage_total", total)
            putInt("coinage_quantity_slot", quantitySlot)
        }))
    }

    fun previewUnits(stack: ItemStack): Int = data(stack).getIntOr("coinage_units", 0)
    fun previewQuantitySlot(stack: ItemStack): Int = data(stack).getIntOr("coinage_quantity_slot", 0)
    fun previewTotal(stack: ItemStack): Long = data(stack).getLongOr("coinage_total", 0)

    fun markOffer(stack: ItemStack, number: Int, price: Long, available: Int) {
        val tag = data(stack)
        tag.remove("item_payment")
        tag.putInt("coinage_offer_number", number)
        tag.putLong("coinage_offer_price", price)
        tag.putInt("coinage_available", available)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun isShop(stack: ItemStack): Boolean = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getBooleanOr("coinage_shop", false) == true

    fun markActivityOpen(stack: ItemStack) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putBoolean("coinage_activity", true)
        }))
    }

    fun isActivityOpen(stack: ItemStack): Boolean = stack.get(DataComponents.CUSTOM_DATA)?.copyTag()?.getBooleanOr("coinage_activity", false) == true

    fun canManage(stack: ItemStack): Boolean = data(stack).let {
        it.getBooleanOr("coinage_shop", false) && it.getBooleanOr("coinage_manage", false)
    }
    fun isStockView(stack: ItemStack): Boolean = data(stack).getBooleanOr("coinage_stock_view", false)
    fun isPawnShop(stack: ItemStack): Boolean = data(stack).contains("coinage_pawn_shop")
    fun nextOffer(stack: ItemStack): Int = data(stack).getIntOr("coinage_next_offer", 1).coerceAtLeast(1)
    fun offerNumber(stack: ItemStack): Int = data(stack).getIntOr("coinage_offer_number", 0)
    fun availableUnits(stack: ItemStack): Int = data(stack).getIntOr("coinage_available", 0)
    fun offerPrice(stack: ItemStack): Long = data(stack).getLongOr("coinage_offer_price", 0)
}
