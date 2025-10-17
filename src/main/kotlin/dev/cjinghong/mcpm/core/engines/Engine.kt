package dev.cjinghong.mcpm.core.engines

import dev.cjinghong.mcpm.core.Market
import dev.cjinghong.mcpm.core.Side

/** Generic AMM engine interface so you can swap LMSR for CPMM later. */
interface Engine {
    fun price(m: Market, side: Side): Double
    /**
     * Buy `shares` of `side` from the market; returns total cost in emeralds and updates market state.
     */
    fun buy(m: Market, side: Side, shares: Int): TradeResult
    /**
     * Sell `shares` of `side` back to the market; returns proceeds in emeralds and updates market state.
     */
    fun sell(m: Market, side: Side, shares: Int): TradeResult
}

data class TradeResult(val shares: Int, val cost: Int = 0, val proceeds: Int = 0, val avgPrice: Double)
