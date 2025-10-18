package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.MarketService
import dev.cjinghong.mcpm.core.Persistence
import dev.cjinghong.mcpm.core.engines.LMSREngine
import org.bukkit.plugin.java.JavaPlugin

class PredictionMarketPlugin : JavaPlugin() {
    lateinit var markets: MarketService
    lateinit var hallGui: HallGUI
    lateinit var tradingHallManager: TradingHallManager

    override fun onEnable() {
        saveDefaultConfig()

        val dataDir = dataFolder; if (!dataDir.exists()) dataDir.mkdirs()
        val engine = LMSREngine(b = 30.0) // liquidity/temperature parameter; higher = flatter prices
        val store = Persistence(dataDir)
        markets = MarketService(engine, store)
        markets.load()
        
        hallGui = HallGUI(markets, this)
        tradingHallManager = TradingHallManager(this, markets)
        
        // Set up callback to update market displays when trades happen
        markets.setMarketUpdateCallback { marketId ->
            tradingHallManager.updateMarketDisplay(marketId)
        }
        
        server.pluginManager.registerEvents(TokenListener(markets), this)
        server.pluginManager.registerEvents(hallGui, this)
        server.pluginManager.registerEvents(tradingHallManager, this)

        getCommand("tradinghall")!!.setExecutor(TradingHallCommand(this))
        getCommand("tradinghall")!!.setTabCompleter(TradingHallCommand(this))
        logger.info("PredictionMarket Trading Hall system enabled!")
    }

    override fun onDisable() {
        markets.save()
    }
}
