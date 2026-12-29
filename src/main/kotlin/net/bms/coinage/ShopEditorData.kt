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
            ShopPresentation.unpack(it.getInt("layout"), it.getInt("featured")),
            it.getBoolean("owner"), ShopRole.entries.getOrNull(it.getInt("role")),
            it.getBoolean("pending"), it.getString("employee"),
            ShopRole.entries.getOrNull(it.getInt("job")) ?: ShopRole.CLERK,
            it.getInt("status"), it.getLong("counter"), it.getInt("choices"),
            PayTerms(it.getInt("wage"), it.getInt("percent")), it.getBoolean("payroll"),
            it.getBoolean("operator"), it.getBoolean("approved"), it.getBoolean("enabled"), it.getLong("resetMinutes")
        )
    }

    fun commission(stack: ItemStack) = data(stack).getString("coinage_commission")
    fun signature(stack: ItemStack) = data(stack).getString("coinage_signature")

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
        val id = data(stack).getInt("payment_icon")
        val item = BuiltInRegistries.ITEM.byId(id) ?: return ItemStack.EMPTY
        if (item is MoneyBagItem) {
            val value = data(stack).getLong("payment_bag_value")
            if (value > 0) return MoneyBagItem.create(value)
        }
        return ItemStack(item)
    }

    fun paymentName(stack: ItemStack) = data(stack).getString("item_payment").takeIf { it.isNotBlank() }

    fun markOwnerControls(stack: ItemStack, automation: Boolean, coins: Long) {
        val tag = data(stack).apply {
            putBoolean("coinage_automation", automation)
            putLong("coinage_stored", coins)
        }
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun isAutomationEnabled(stack: ItemStack): Boolean = data(stack).getBoolean("coinage_automation")
    fun storedCoins(stack: ItemStack): Long = data(stack).getLong("coinage_stored")

    fun markOrderPreview(stack: ItemStack, units: Int, total: Long, quantitySlot: Int) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putInt("coinage_units", units)
            putLong("coinage_total", total)
            putInt("coinage_quantity_slot", quantitySlot)
        }))
    }

    fun previewUnits(stack: ItemStack): Int = data(stack).getInt("coinage_units")
    fun previewQuantitySlot(stack: ItemStack): Int = data(stack).getInt("coinage_quantity_slot")
    fun previewTotal(stack: ItemStack): Long = data(stack).getLong("coinage_total")

    fun markOffer(stack: ItemStack, number: Int, price: Long, available: Int) {
        val tag = data(stack)
        tag.remove("item_payment")
        tag.putInt("coinage_offer_number", number)
        tag.putLong("coinage_offer_price", price)
        tag.putInt("coinage_available", available)
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag))
    }

    fun isShop(stack: ItemStack): Boolean = stack.get(DataComponents.CUSTOM_DATA)?.contains("coinage_shop") == true

    fun markActivityOpen(stack: ItemStack) {
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(CompoundTag().apply {
            putBoolean("coinage_activity", true)
        }))
    }

    fun isActivityOpen(stack: ItemStack): Boolean = stack.get(DataComponents.CUSTOM_DATA)?.contains("coinage_activity") == true

    fun canManage(stack: ItemStack): Boolean = data(stack).let {
        it.getBoolean("coinage_shop") && it.getBoolean("coinage_manage")
    }
    fun isStockView(stack: ItemStack): Boolean = data(stack).getBoolean("coinage_stock_view")
    fun isPawnShop(stack: ItemStack): Boolean = data(stack).contains("coinage_pawn_shop")
    fun nextOffer(stack: ItemStack): Int = data(stack).getInt("coinage_next_offer").coerceAtLeast(1)
    fun offerNumber(stack: ItemStack): Int = data(stack).getInt("coinage_offer_number")
    fun availableUnits(stack: ItemStack): Int = data(stack).getInt("coinage_available")
    fun offerPrice(stack: ItemStack): Long = data(stack).getLong("coinage_offer_price")
}
