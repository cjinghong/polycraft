package dev.cjinghong.mcpm.core.engines

import dev.cjinghong.mcpm.core.Market
import dev.cjinghong.mcpm.core.Side
import kotlin.math.exp
import kotlin.math.ln

/**
 * LMSR market maker (Hanson). Simple, robust for binary markets in a game server.
 * Price_y = exp(qy/b) / (exp(qy/b) + exp(qn/b))
 * Cost(q) = b * ln(exp(qy/b) + exp(qn/b))
 */
class LMSREngine(private val b: Double) : Engine {
    override fun price(m: Market, side: Side): Double {
        val ey = exp(m.qYes / b)
        val en = exp(m.qNo / b)
        val pYes = ey / (ey + en)
        return if (side == Side.YES) pYes else 1 - pYes
    }

    override fun buy(m: Market, side: Side, shares: Int): TradeResult {
        val before = cost(m.qYes, m.qNo)
        if (side == Side.YES) m.qYes += shares else m.qNo += shares
        val after = cost(m.qYes, m.qNo)
        val cost = (after - before).coerceAtLeast(0.0)
        return TradeResult(shares = shares, cost = kotlin.math.round(cost).toInt(), avgPrice = cost / shares)
    }

    override fun sell(m: Market, side: Side, shares: Int): TradeResult {
        val before = cost(m.qYes, m.qNo)
        if (side == Side.YES) m.qYes -= shares else m.qNo -= shares
        val after = cost(m.qYes, m.qNo)
        val proceeds = (before - after).coerceAtLeast(0.0)
        return TradeResult(shares = shares, proceeds = kotlin.math.round(proceeds).toInt(), avgPrice = proceeds / shares)
    }

    private fun cost(qy: Int, qn: Int): Double = b * ln(exp(qy / b) + exp(qn / b))
}
