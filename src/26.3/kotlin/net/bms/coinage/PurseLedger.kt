package net.bms.coinage

import com.mojang.serialization.Codec
import com.mojang.serialization.codecs.RecordCodecBuilder
import java.math.BigInteger
import java.util.Optional
import java.util.PriorityQueue
import java.util.UUID
import net.minecraft.core.UUIDUtil
import net.minecraft.resources.Identifier
import net.minecraft.server.MinecraftServer
import net.minecraft.world.level.saveddata.SavedData

internal class PurseLedger : SavedData() {
    var shopMarket = ShopMarket()
        private set

    val contracts = Contracts(::setDirty)
    val commissions = CommissionBook(this, ::setDirty)
    private var server: MinecraftServer? = null
    private val balances = HashMap<UUID, Long>()
    val accounts = PurseAccounts(::setDirty)

    fun known(player: UUID) = player in balances || accounts.name(player) != null

    private val autoCollectPlayers = HashSet<UUID>()

    fun autoCollect(player: UUID): Boolean = player in autoCollectPlayers

    fun setAutoCollect(player: UUID, enabled: Boolean) {
        val changed = if (enabled) autoCollectPlayers.add(player) else autoCollectPlayers.remove(player)
        if (changed) setDirty()
    }

    fun balance(player: UUID): Long = balances[player] ?: 0L

    fun setBalance(player: UUID, balance: Long) {
        require(balance >= 0)
        if (balance == balance(player)) return
        if (balance == 0L) balances.remove(player) else balances[player] = balance
        setDirty()
        server?.let { PurseSync.changed(it, player) }
    }

    fun transfer(from: UUID, to: UUID, amount: Long): Boolean {
        require(from != to && amount > 0)
        val sender = balance(from)
        val recipient = balance(to)
        if (sender < amount || recipient > Long.MAX_VALUE - amount) return false
        setBalance(from, sender - amount)
        setBalance(to, recipient + amount)
        return true
    }

    fun totalBalance(): BigInteger =
        balances.values.fold(BigInteger.ZERO) { total, balance -> total + BigInteger.valueOf(balance) }

    fun richest(limit: Int): List<Map.Entry<UUID, Long>> {
        val order = compareByDescending<Map.Entry<UUID, Long>> { it.value }.thenBy { it.key }
        val best = PriorityQueue(limit, order.reversed())
        for (entry in balances.entries) {
            if (best.size < limit) {
                best.add(entry)
            } else if (order.compare(entry, best.element()) < 0) {
                best.remove()
                best.add(entry)
            }
        }
        return best.sortedWith(order)
    }

    companion object {
        internal val codec: Codec<PurseLedger> = RecordCodecBuilder.create { instance ->
            instance.group(
                PurseAccounts.codec.optionalFieldOf("accounts", emptyMap()).forGetter<PurseLedger> { it.accounts.snapshot() },
                Codec.unboundedMap(UUIDUtil.STRING_CODEC, Codec.LONG).fieldOf("balances")
                    .forGetter<PurseLedger> { it.balances.toMap() },
                UUIDUtil.STRING_CODEC.listOf().optionalFieldOf("auto_collect", emptyList())
                    .forGetter<PurseLedger> { it.autoCollectPlayers.sorted() },
                Contracts.codec.optionalFieldOf("contracts", emptyMap())
                    .forGetter<PurseLedger> { it.contracts.snapshot() },
                CommissionBook.codec.optionalFieldOf("commissions", emptyList())
                    .forGetter<PurseLedger> { it.commissions.encode() },
                ShopMarket.codec.optionalFieldOf("shop_market").forGetter<PurseLedger> { Optional.of(it.shopMarket) }
            ).apply(instance) { names, values, autoCollect, signatures, orders, market ->
                PurseLedger().apply {
                    accounts.restore(names)
                    contracts.restore(signatures)
                    commissions.decode(orders)
                    autoCollectPlayers.addAll(autoCollect)
                    market.ifPresent { shopMarket = it }
                    values.forEach { (id, value) -> if (value > 0) balances[id] = value }
                }
            }
        }

        private val type = SavedDataTypes.create(
            Identifier.fromNamespaceAndPath(MOD_ID, "purses"), ::PurseLedger, codec
        )

        fun get(server: MinecraftServer): PurseLedger = server.overworld().dataStorage.computeIfAbsent(type).also { it.server = server }
    }
}
