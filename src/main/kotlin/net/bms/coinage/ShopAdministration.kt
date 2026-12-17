package net.bms.coinage

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.BoolArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType
import java.util.function.Predicate
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands.argument
import net.minecraft.commands.Commands.literal
import net.minecraft.network.chat.Component
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

internal object ShopAdministration {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>, operator: Predicate<CommandSourceStack>) {
        dispatcher.register(literal("coinage").then(literal("shop")
            .then(literal("manage").requires(operator).executes {
                val player = it.source.playerOrException
                val shop = target(it.source)
                if (!player.isAlive || player.isSpectator) return@executes 0
                player.openMenu(shop)
                (player.containerMenu as? ShopMenu)?.openManagement(player) ?: 0
            })
            .then(literal("inspect").requires(operator)
                .executes { inspect(it, 1) }
                .then(argument("page", IntegerArgumentType.integer(1))
                    .executes { inspect(it, IntegerArgumentType.getInteger(it, "page")) }))
            .then(literal("market").requires(operator)
                .executes { market(it, null) }
                .then(argument("enabled", BoolArgumentType.bool())
                    .executes { market(it, BoolArgumentType.getBool(it, "enabled")) }))))
    }

    private fun target(source: CommandSourceStack): ShopEntity {
        val player = source.playerOrException
        val hit = player.pick(6.0, 0f, false) as? BlockHitResult
        val shop = if (hit?.type == HitResult.Type.BLOCK) player.level().getBlockEntity(hit.blockPos) as? ShopEntity else null
        if (shop == null || !shop.isOperator(player)) {
            throw SimpleCommandExceptionType(Component.translatable("command.coinage.look_at_shop")).create()
        }
        return shop
    }

    private fun status(shop: ShopEntity) = Component.translatable(when {
        !shop.marketApproved -> "command.coinage.market.fixed"
        CurrencyValues.configuration?.market?.enabled != true -> "command.coinage.market.paused"
        else -> "command.coinage.market.active"
    })

    private fun market(context: CommandContext<CommandSourceStack>, enabled: Boolean?): Int {
        val source = context.source
        val shop = target(source)
        if (enabled != null && !shop.approveMarket(source.playerOrException, enabled)) {
            source.sendFailure(Component.translatable("command.coinage.market.unclaimed"))
            return 0
        }
        source.sendSuccess({ status(shop) }, enabled != null)
        return 1
    }

    // Report directly so inspection never claims the block or grants inventory access.
    private fun inspect(context: CommandContext<CommandSourceStack>, page: Int): Int {
        val source = context.source
        val shop = target(source)
        if (page > shop.pageCount) {
            source.sendFailure(Component.translatable("command.coinage.inspect.page", shop.pageCount))
            return 0
        }
        val owner = shop.owner?.let { source.server.playerList.getPlayer(it)?.name ?: Component.literal(it.toString()) }
            ?: Component.translatable("command.coinage.inspect.unclaimed")
        source.sendSuccess({ Component.translatable("command.coinage.inspect.summary",
            shop.displayName, owner, shop.storedCoins, page, shop.pageCount) }, false)
        source.sendSuccess({ status(shop) }, false)
        val market = shop.market(source.playerOrException)
        for (offer in shop.pageOffers(page - 1)) {
            val price = shop.quote(offer, market)
            val amount = if (offer.barter) offer.amount() else Component.translatable("command.coinage.inspect.coins", price)
            val available = shop.availability(offer, price)
            val units = if (available == ShopTrade.UNLIMITED) Component.translatable("command.coinage.inspect.unlimited")
                else Component.literal(available.toString())
            source.sendSuccess({ Component.translatable("command.coinage.inspect.offer",
                offer.number + 1, offer.stack.count, offer.stack.hoverName, amount, units) }, false)
        }
        return 1
    }
}
