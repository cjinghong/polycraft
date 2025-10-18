package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.MarketService
import dev.cjinghong.mcpm.core.Market
import dev.cjinghong.mcpm.core.Side
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Location
import org.bukkit.Material
import org.bukkit.World
import org.bukkit.block.Block
import org.bukkit.block.BlockFace
import org.bukkit.block.data.Directional
import org.bukkit.block.data.BlockData
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.block.Action
import org.bukkit.event.block.BlockBreakEvent
import org.bukkit.event.player.PlayerInteractEvent
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.plugin.Plugin

class TradingHallManager(private val plugin: Plugin, private val markets: MarketService) : Listener {
    private val tradingHalls: MutableMap<String, TradingHall> = mutableMapOf()
    private val marketBlocks: MutableMap<Location, String> = mutableMapOf() // Location -> Market ID
    private val protectedBlocks = mutableSetOf<Location>() // Blocks that cannot be broken

    data class TradingHall(
        val id: String,
        val center: Location,
        val marketId: String,
        val question: String
    )

    fun createTradingHall(player: Player, hallId: String, question: String): TradingHall {
        val center = player.location.clone()
        // Place the trading hall 3 blocks above the highest block to ensure it's above ground
        center.y = center.world.getHighestBlockYAt(center.blockX, center.blockZ).toDouble() + 3
        
        // Create the market first
        val marketId = hallId // Use hall ID as market ID
        markets.create(marketId, question)
        
        val hall = TradingHall(hallId, center, marketId, question)
        tradingHalls[hallId] = hall
        
        // Create the basic structure
        buildTradingHallStructure(center)
        
        // Create the market display in the center
        val lecternLocation = createMarketDisplay(center, markets.require(marketId))
        marketBlocks[lecternLocation] = marketId
        
        player.sendMessage("${ChatColor.GREEN}Trading Hall '$hallId' created at ${center.x}, ${center.y}, ${center.z}")
        player.sendMessage("${ChatColor.YELLOW}Market: $question")
        return hall
    }

    private fun buildTradingHallStructure(center: Location) {
        val world = center.world
        
        // Create a 15x15 platform
        for (x in -7..7) {
            for (z in -7..7) {
                val block = world.getBlockAt(center.x.toInt() + x, center.y.toInt() - 1, center.z.toInt() + z)
                setUnbreakableBlock(block, Material.SMOOTH_STONE)
            }
        }
        
        // Create walls
        for (y in 0..3) {
            for (x in -7..7) {
                for (z in -7..7) {
                    if (x == -7 || x == 7 || z == -7 || z == 7) {
                        val block = world.getBlockAt(center.x.toInt() + x, center.y.toInt() + y, center.z.toInt() + z)
                        setUnbreakableBlock(block, Material.SMOOTH_STONE)
                    }
                }
            }
        }
        
        // Create entrance
        for (y in 0..2) {
            val block = world.getBlockAt(center.x.toInt(), center.y.toInt() + y, center.z.toInt() - 7)
            block.type = Material.AIR
        }
        
        // Add lighting
        for (x in -6..6 step 3) {
            for (z in -6..6 step 3) {
                val block = world.getBlockAt(center.x.toInt() + x, center.y.toInt() + 4, center.z.toInt() + z)
                setUnbreakableBlock(block, Material.GLOWSTONE)
            }
        }
    }

    private fun setUnbreakableBlock(block: Block, material: Material) {
        block.type = material
        // Add this block to the protected blocks set
        protectedBlocks.add(block.location)
    }


    private fun createMarketDisplay(location: Location, market: Market): Location {
        val world = location.world
        val block = world.getBlockAt(location)
        
        plugin.logger.info("Creating market display at location: ${location}")
        plugin.logger.info("Block location: ${block.location}")
        
        // Create a lectern with the market info
        block.type = Material.LECTERN
        protectedBlocks.add(block.location)
        
        // Set up the lectern to face toward the entrance (north)
        val lecternData = block.blockData as Directional
        lecternData.facing = BlockFace.NORTH
        block.blockData = lecternData
        
        // Add a wall sign above with market info
        val signBlock = world.getBlockAt(location.x.toInt(), location.y.toInt() + 1, location.z.toInt())
        signBlock.type = Material.OAK_WALL_SIGN
        protectedBlocks.add(signBlock.location)

        // Set up the wall sign to face the same direction as the lectern
        val signData = signBlock.blockData as Directional
        signData.facing = BlockFace.NORTH
        signBlock.blockData = signData
        
        // Set up the sign with market information
        val signState = signBlock.state as org.bukkit.block.Sign
        signState.setLine(0, "§6${market.id}")
        signState.setLine(1, "§e${market.question.take(15)}${if (market.question.length > 15) "..." else ""}")
        
        if (market.resolved != null) {
            // Market is resolved
            val winnerColor = if (market.resolved == Side.YES) "§a" else "§c"
            signState.setLine(2, "${winnerColor}RESOLVED: ${market.resolved}")
            signState.setLine(3, "§7Click to redeem shares")
        } else {
            // Market is still open - show odds and prices
            val (yesPrice, noPrice) = markets.getPrices(market.id)
            signState.setLine(2, "§aYES: ${"%.1f".format(market.pYes() * 100)}% §7(${"%.2f".format(yesPrice)} em)")
            signState.setLine(3, "§cNO: ${"%.1f".format((1 - market.pYes()) * 100)}% §7(${"%.2f".format(noPrice)} em)")
        }
        signState.update()
        
        // Create a book with market details
        val book = ItemStack(Material.WRITTEN_BOOK)
        val bookMeta = book.itemMeta as org.bukkit.inventory.meta.BookMeta
        bookMeta.title = market.question
        bookMeta.author = "Prediction Market"
        bookMeta.pages = listOf(
            "Market: ${market.id}\n\nQuestion: ${market.question}\n\nStatus: ${if (market.open) "Open" else "Closed"}\n\nCurrent Odds:\nYES: ${"%.1f".format(market.pYes() * 100)}%\nNO: ${"%.1f".format((1 - market.pYes()) * 100)}%",
            "How to Trade:\n\nClick the lectern to open the trading interface.\n\nYou can buy YES or NO shares using emeralds.\n\nShares can be sold back at any time.\n\nWhen the market resolves, winning shares pay out 1 emerald each."
        )
        book.itemMeta = bookMeta
        
        // Place the book in the lectern (this would require NMS or a different approach in practice)
        // For now, we'll use a different approach with item frames
        
        plugin.logger.info("Market display created, returning lectern location: ${block.location}")
        return block.location
    }

    fun removeTradingHall(hallId: String): Boolean {
        val hall = tradingHalls.remove(hallId) ?: return false
        
        // Remove the market block for this hall
        marketBlocks.remove(hall.center)
        
        // Clear the structure (optional - might want to keep it)
        clearTradingHallStructure(hall.center)
        
        return true
    }

    private fun clearTradingHallStructure(center: Location) {
        val world = center.world
        
        // Clear the platform and walls
        for (y in -1..4) {
            for (x in -8..8) {
                for (z in -8..8) {
                    val block = world.getBlockAt(center.x.toInt() + x, center.y.toInt() + y, center.z.toInt() + z)
                    if (block.type == Material.SMOOTH_STONE || block.type == Material.GLOWSTONE || block.type == Material.LECTERN || block.type == Material.OAK_WALL_SIGN) {
                        block.type = Material.AIR
                        // Remove from protected blocks set
                        protectedBlocks.remove(block.location)
                    }
                }
            }
        }
    }

    fun getTradingHall(hallId: String): TradingHall? = tradingHalls[hallId]
    fun getAllTradingHalls(): Map<String, TradingHall> = tradingHalls.toMap()

    @EventHandler
    fun onPlayerInteract(event: PlayerInteractEvent) {
        val gui = plugin.server.pluginManager.getPlugin("PredictionMarket") as PredictionMarketPlugin

        gui.logger.info("Player interacted with block: ${event.action}")

        if (event.action != Action.RIGHT_CLICK_BLOCK) return
        
        val block = event.clickedBlock ?: return
        val location = block.location
        
        gui.logger.info("Location: ${location}")

        // Check if this is a market block (lectern)
        gui.logger.info("Checking marketBlocks map. Total entries: ${marketBlocks.size}")
        gui.logger.info("Looking for location: ${location}")
        gui.logger.info("Available locations in map:")
        marketBlocks.forEach { (loc, id) ->
            gui.logger.info("  - ${loc} -> ${id}")
        }
        
        val marketId = marketBlocks[location]
        gui.logger.info("Found marketId: ${marketId}")
        
        if (marketId == null) {
            gui.logger.info("No market found for this location, returning")
            return
        }
        
        gui.logger.info("Market ID: ${marketId}")

        event.isCancelled = true
        
        val market = markets.require(marketId)
        
        if (market.resolved != null) {
            // Market is resolved - handle redemption
            try {
                val payout = markets.redeem(event.player.uniqueId, marketId)
                if (payout > 0) {
                    event.player.sendMessage("${ChatColor.GREEN}Redeemed ${payout} emeralds from winning shares!")
                } else {
                    event.player.sendMessage("${ChatColor.YELLOW}No winning shares to redeem.")
                }
            } catch (e: Exception) {
                event.player.sendMessage("${ChatColor.RED}Error redeeming shares: ${e.message}")
            }
        } else {
            // Market is still open - open the trading GUI
            gui.hallGui.openMarketDetail(event.player, marketId)
        }
    }

    @EventHandler
    fun onBlockBreak(event: BlockBreakEvent) {
        val location = event.block.location
        if (protectedBlocks.contains(location)) {
            event.isCancelled = true
            event.player.sendMessage("${ChatColor.RED}You cannot break this block! It's part of a trading hall.")
        }
    }

    fun updateMarketDisplay(marketId: String) {
        // Find the location for this market and update its display
        marketBlocks.entries.find { it.value == marketId }?.let { (location, _) ->
            val market = markets.require(marketId)
            
            // Update the sign above the lectern
            val signBlock = location.world.getBlockAt(location.x.toInt(), location.y.toInt() + 1, location.z.toInt())
            if (signBlock.type == Material.OAK_WALL_SIGN) {
                val signState = signBlock.state as org.bukkit.block.Sign
                signState.setLine(0, "§6${market.id}")
                signState.setLine(1, "§e${market.question.take(15)}${if (market.question.length > 15) "..." else ""}")
                
                if (market.resolved != null) {
                    // Market is resolved
                    val winnerColor = if (market.resolved == Side.YES) "§a" else "§c"
                    signState.setLine(2, "${winnerColor}RESOLVED: ${market.resolved}")
                    signState.setLine(3, "§7Click to redeem shares")
                } else {
                    // Market is still open - show odds and prices
                    val (yesPrice, noPrice) = markets.getPrices(marketId)
                    signState.setLine(2, "§aYES: ${"%.1f".format(market.pYes() * 100)}% §7(${"%.2f".format(yesPrice)} em)")
                    signState.setLine(3, "§cNO: ${"%.1f".format((1 - market.pYes()) * 100)}% §7(${"%.2f".format(noPrice)} em)")
                }
                signState.update()
            }
        }
    }
}
