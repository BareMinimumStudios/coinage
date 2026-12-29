package net.bms.coinage

import com.mojang.brigadier.CommandDispatcher
import com.mojang.brigadier.arguments.BoolArgumentType
import com.mojang.brigadier.arguments.IntegerArgumentType
import com.mojang.brigadier.arguments.StringArgumentType
import com.mojang.brigadier.context.CommandContext
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType
import java.util.UUID
import java.util.function.Predicate
import me.fzzyhmstrs.fzzy_config.api.ConfigApi
import net.minecraft.commands.CommandSourceStack
import net.minecraft.commands.Commands.argument
import net.minecraft.commands.Commands.literal
import net.minecraft.core.registries.BuiltInRegistries
import net.minecraft.network.chat.Component
import net.minecraft.world.InteractionHand
import net.minecraft.world.phys.BlockHitResult
import net.minecraft.world.phys.HitResult

internal object ShopAdministration {
    fun register(dispatcher: CommandDispatcher<CommandSourceStack>, operator: Predicate<CommandSourceStack>) {
        dispatcher.register(literal("coinage").then(literal("balance")
            .then(literal("offline").requires(operator)
                .then(argument("account", StringArgumentType.word()).executes {
                    offlineBalance(it.source, StringArgumentType.getString(it, "account"))
                }))))
        dispatcher.register(literal("coinage").then(literal("commissions")
            .then(literal("resolve").requires(operator)
                .then(argument("id", StringArgumentType.word()).then(literal("refund").executes {
                    CommissionService.resolve(it.source.playerOrException, StringArgumentType.getString(it, "id"))
                })))))
        dispatcher.register(literal("coinage").then(literal("contract").then(literal("sign")
            .then(argument("offhand", BoolArgumentType.bool())
                .then(argument("count", IntegerArgumentType.integer(1, 16)).executes {
                    val hand = if (BoolArgumentType.getBool(it, "offhand")) InteractionHand.OFF_HAND else InteractionHand.MAIN_HAND
                    val count = IntegerArgumentType.getInteger(it, "count")
                    if (Contracts.sign(it.source.playerOrException, hand, count)) 1 else 0
                })))))
        dispatcher.register(literal("coinage").then(literal("market")
            .requires { operator.test(it) && it.player?.isMarketOperator() != false }
            .executes {
                val player = it.source.playerOrException
                if (!player.isMarketOperator()) return@executes 0
                ShopEditing.send(player, ShopEditPayloads.Result(0, 0, OPEN_MARKET))
                1
            }
            .then(literal("history").then(argument("item", StringArgumentType.greedyString()).executes {
                if (!it.source.playerOrException.isMarketOperator()) return@executes 0
                val item = StringArgumentType.getString(it, "item")
                if (item.length !in 1..128) return@executes 0
                val history = PurseLedger.get(it.source.server).shopMarket.history(item)
                ShopEditing.send(it.source.playerOrException, ShopEditPayloads.Result(0, 0, HISTORY, item, history))
                1
            }))
            .then(literal("set").then(argument("entry", StringArgumentType.greedyString())
                .executes { updateMarket(it, false) }))
            .then(literal("remove").then(argument("entry", StringArgumentType.greedyString())
                .executes { updateMarket(it, true) }))))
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

    const val HISTORY = 103
    const val OPEN_MARKET = 100
    const val SAVED = 101
    const val INVALID = 102

    private fun offlineBalance(source: CommandSourceStack, account: String): Int {
        val ledger = PurseLedger.get(source.server)
        val id = if (account.length == 36) runCatching { UUID.fromString(account) }.getOrNull()?.takeIf(ledger::known)
            else ledger.accounts.find(source.server, account)
        if (id == null) {
            source.sendFailure(Component.translatable("command.coinage.balance.unknown"))
            return 0
        }
        val balance = ledger.balance(id)
        val name = ledger.accounts.name(id) ?: account
        source.sendSuccess({ Component.translatable("command.coinage.balance.offline", name, balance, id.toString()) }, false)
        return balance.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }

    private fun updateMarket(context: CommandContext<CommandSourceStack>, remove: Boolean): Int {
        val source = context.source
        // A redirected command can change the acting player after Brigadier checks the tree.
        if (source.player?.isMarketOperator() == false) return 0
        val config = CurrencyValues.configuration ?: return 0
        val parts = StringArgumentType.getString(context, "entry").trim().split(' ', limit = 2)
        val item = parts.first()
        val value = parts.getOrNull(1)?.trim()
        val valid = if (remove) value == null && item in config.market.priceLimits
            else MarketRule.parse(value) != null && item != "minecraft:air" &&
                BuiltInRegistries.ITEM.keySet().any { it.toString() == item }
        if (valid) {
            val rules = config.market.priceLimits
            config.market.priceLimits = if (remove) rules - item else rules + (item to checkNotNull(value))
            config.save()
            ConfigApi.network().syncConfig(config, source.server)
            source.sendSuccess({ Component.translatable("command.coinage.market.saved", item) }, true)
        } else source.sendFailure(Component.translatable("command.coinage.market.invalid"))
        source.player?.let { ShopEditing.send(it, ShopEditPayloads.Result(0, 0, if (valid) SAVED else INVALID)) }
        return if (valid) 1 else 0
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
