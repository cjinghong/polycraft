package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.MarketService
import dev.cjinghong.mcpm.core.Persistence
import dev.cjinghong.mcpm.core.engines.LMSREngine
import org.bukkit.plugin.java.JavaPlugin

class PredictionMarketPlugin : JavaPlugin() {
    lateinit var markets: MarketService

    override fun onEnable() {
        saveDefaultConfig()
        val dataDir = dataFolder
        if (!dataDir.exists()) dataDir.mkdirs()

        val engine = LMSREngine(b = 30.0) // liquidity/temperature parameter; higher = flatter prices
        val store = Persistence(dataDir)
        markets = MarketService(engine, store)
        markets.load()

        getCommand("pm")!!.setExecutor(PmCommand(this))
        server.pluginManager.registerEvents(TokenListener(markets), this)
        logger.info("PredictionMarket enabled with ${markets.count()} markets")
    }

    override fun onDisable() {
        markets.save()
    }
}
