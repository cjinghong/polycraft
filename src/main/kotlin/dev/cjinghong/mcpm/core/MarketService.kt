package dev.cjinghong.mcpm.core

import kotlinx.serialization.Serializable
import dev.cjinghong.mcpm.core.engines.Engine
import dev.cjinghong.mcpm.core.engines.TradeResult
import org.bukkit.Bukkit
import org.bukkit.Material
import org.bukkit.entity.Player
import java.io.File
import java.util.*

class MarketService(private val engine: Engine, private val store: Persistence) {
    private var db: Db = Db()
    private var onMarketUpdate: ((String) -> Unit)? = null
    
    fun setMarketUpdateCallback(callback: (String) -> Unit) {
        onMarketUpdate = callback
    }

    fun load() { db = store.load() }
    fun save() { store.save(db) }
    fun count() = db.markets.size

    fun list(): List<Market> = db.markets.values.sortedBy { it.id }
    fun require(id: String): Market = db.markets[id] ?: throw IllegalArgumentException("Unknown market $id")

    fun create(id: String, question: String) {
        require(!db.markets.containsKey(id)) { "Market $id exists" }
        db.markets[id] = Market(id = id, question = question)
        save()
    }

    fun buy(uuid: UUID, id: String, side: Side, shares: Int): TradeResult {
        val m = require(id)
        require(m.open && m.resolved == null) { "Market not open" }
        val player = player(uuid) ?: throw IllegalArgumentException("Player not online")
        val emeraldsPaid = engine.buy(m, side, shares).also { ensureEmeralds(player, it.cost) }.cost
        withdrawEmeralds(player, emeraldsPaid)

        val pos = db.positions.getOrPut(key(id, uuid)) { Position(id, uuid) }
        if (side == Side.YES) pos.yes += shares else pos.no += shares
        save()
        onMarketUpdate?.invoke(id)
        return engine.buy(m, side, 0).copy(cost = emeraldsPaid, avgPrice = engine.price(m, side)) // reflect latest price
    }

    fun sell(uuid: UUID, id: String, side: Side, shares: Int): TradeResult {
        val m = require(id)
        require(m.open && m.resolved == null) { "Market not open" }
        val pos = db.positions.getOrPut(key(id, uuid)) { Position(id, uuid) }
        if (side == Side.YES) require(pos.yes >= shares) { "Not enough YES shares" } else require(pos.no >= shares) { "Not enough NO shares" }

        val result = engine.sell(m, side, shares)
        val player = player(uuid) ?: throw IllegalArgumentException("Player not online")
        depositEmeralds(player, result.proceeds)
        if (side == Side.YES) pos.yes -= shares else pos.no -= shares
        save()
        onMarketUpdate?.invoke(id)
        return result
    }

    fun position(uuid: UUID, id: String): PositionView {
        val pos = db.positions.getOrPut(key(id, uuid)) { Position(id, uuid) }
        return PositionView(pos.marketId, pos.owner, pos.yes, pos.no, pnl = 0)
    }

    fun getBalance(uuid: UUID): Int {
        return db.ledger.emeralds[uuid.toString()] ?: 0
    }

    fun getPrices(marketId: String): Pair<Double, Double> {
        val market = require(marketId)
        val yesPrice = engine.price(market, Side.YES)
        val noPrice = engine.price(market, Side.NO)
        return Pair(yesPrice, noPrice)
    }

    fun resolve(id: String, winner: Side): Market {
        val m = require(id)
        m.open = false
        m.resolved = winner
        save()
        return m
    }

    fun redeem(uuid: UUID, id: String): Int {
        val m = require(id)
        require(m.resolved != null && !m.open) { "Not resolved" }
        val pos = db.positions[key(id, uuid)] ?: return 0
        val player = player(uuid) ?: throw IllegalArgumentException("Player not online")
        val winnerShares = if (m.resolved == Side.YES) pos.yes else pos.no
        val loserShares = if (m.resolved == Side.YES) pos.no else pos.yes
        val payout = winnerShares // 1 emerald per winning share (simple payout)
        depositEmeralds(player, payout)
        pos.yes = 0; pos.no = 0
        save()
        return payout
    }

    private fun ensureEmeralds(p: Player, needed: Int) {
        val have = p.inventory.contents.filterNotNull().filter { it.type == Material.EMERALD }.sumOf { it.amount }
        require(have >= needed) { "Need $needed emeralds; you have $have" }
    }

    private fun withdrawEmeralds(p: Player, amount: Int) {
        var left = amount
        val inv = p.inventory
        for (slot in 0 until inv.size) {
            val stack = inv.getItem(slot) ?: continue
            if (stack.type != Material.EMERALD) continue
            val take = minOf(left, stack.amount)
            stack.amount -= take
            if (stack.amount <= 0) inv.setItem(slot, null)
            left -= take
            if (left <= 0) break
        }
    }

    private fun depositEmeralds(p: Player, amount: Int) {
        var left = amount
        while (left > 0) {
            val give = minOf(64, left)
            p.inventory.addItem(org.bukkit.inventory.ItemStack(Material.EMERALD, give))
            left -= give
        }
    }

    private fun player(uuid: UUID) = Bukkit.getPlayer(uuid)
}

@Serializable
data class PositionView(
    val marketId: String,
    @Serializable(with = UUIDSerializer::class)
    val owner: UUID,
    val yes: Int,
    val no: Int,
    val pnl: Int,
)

