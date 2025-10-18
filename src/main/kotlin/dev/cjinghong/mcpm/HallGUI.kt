package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.MarketService
import dev.cjinghong.mcpm.core.Market
import dev.cjinghong.mcpm.core.Side
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.Material
import org.bukkit.entity.Player
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.inventory.InventoryClickEvent
import org.bukkit.inventory.Inventory
import org.bukkit.inventory.ItemStack
import org.bukkit.inventory.meta.ItemMeta
import org.bukkit.inventory.meta.SkullMeta

class HallGUI(private val markets: MarketService, private val plugin: PredictionMarketPlugin) : Listener {
    private val openMenus: MutableMap<Player, String> = mutableMapOf()

    fun openHallOverview(player: Player) {
        val halls = plugin.tradingHallManager.getAllTradingHalls()
        val inventorySize = ((halls.size + 8) / 9) * 9 // Round up to nearest 9
        val inv: Inventory = Bukkit.createInventory(null, inventorySize, "${ChatColor.GOLD}Trading Halls")

        halls.values.forEachIndexed { index, hall ->
            val market = markets.require(hall.marketId)
            val item = createHallItem(hall, market, player.uniqueId)
            inv.setItem(index, item)
        }

        // Add control buttons at the bottom
        val controlStart = (halls.size / 9) * 9
        if (controlStart < inventorySize) {
            // Refresh button
            val refreshItem = ItemStack(Material.EMERALD)
            val refreshMeta = refreshItem.itemMeta!!
            refreshMeta.setDisplayName("${ChatColor.GREEN}Refresh Markets")
            refreshMeta.lore = listOf("Click to refresh the market list")
            refreshItem.itemMeta = refreshMeta
            inv.setItem(controlStart, refreshItem)

            // Balance display
            val balance = markets.getBalance(player.uniqueId)
            val balanceItem = ItemStack(Material.GOLD_INGOT)
            val balanceMeta = balanceItem.itemMeta!!
            balanceMeta.setDisplayName("${ChatColor.YELLOW}Your Balance")
            balanceMeta.lore = listOf("${ChatColor.WHITE}Emeralds: $balance")
            balanceItem.itemMeta = balanceMeta
            inv.setItem(controlStart + 1, balanceItem)

            // Portfolio summary
            val portfolioItem = ItemStack(Material.CHEST)
            val portfolioMeta = portfolioItem.itemMeta!!
            portfolioMeta.setDisplayName("${ChatColor.BLUE}Your Portfolio")
            val portfolioLore = mutableListOf<String>()
            halls.values.forEach { hall ->
                val position = markets.position(player.uniqueId, hall.marketId)
                if (position.yes > 0 || position.no > 0) {
                    portfolioLore.add("${ChatColor.WHITE}${hall.id}: YES=${position.yes}, NO=${position.no}")
                }
            }
            if (portfolioLore.isEmpty()) {
                portfolioLore.add("${ChatColor.GRAY}No positions")
            }
            portfolioMeta.lore = portfolioLore
            portfolioItem.itemMeta = portfolioMeta
            inv.setItem(controlStart + 2, portfolioItem)
        }

        player.openInventory(inv)
        openMenus[player] = "hall_overview"
    }

    fun openMarketDetail(player: Player, marketId: String) {
        val market = markets.require(marketId)
        val inv: Inventory = Bukkit.createInventory(null, 27, "${ChatColor.GOLD}Market: ${market.id}")

        // Market info
        val infoItem = ItemStack(Material.BOOK)
        val infoMeta = infoItem.itemMeta!!
        infoMeta.setDisplayName("${ChatColor.YELLOW}${market.question}")
        val status = if (market.open) "${ChatColor.GREEN}Open" else "${ChatColor.RED}Closed"
        val resolved = if (market.resolved != null) " ${ChatColor.GOLD}[RESOLVED: ${market.resolved}]" else ""
        infoMeta.lore = listOf(
            "Status: $status$resolved",
            "YES Odds: ${"%.1f".format(market.pYes() * 100)}%",
            "NO Odds: ${"%.1f".format((1 - market.pYes()) * 100)}%",
            "",
            "Click YES/NO buttons to trade"
        )
        infoItem.itemMeta = infoMeta
        inv.setItem(4, infoItem)

        // YES trading buttons
        val yesItem = ItemStack(Material.LIME_CONCRETE)
        val yesMeta = yesItem.itemMeta!!
        yesMeta.setDisplayName("${ChatColor.GREEN}Buy YES Shares")
        yesMeta.lore = listOf(
            "Price: ${"%.2f".format(market.pYes() * 100)}%",
            "",
            "Left Click: Buy 1 share",
            "Right Click: Buy 10 shares",
            "Shift+Click: Buy 100 shares"
        )
        yesItem.itemMeta = yesMeta
        inv.setItem(10, yesItem)

        // NO trading buttons
        val noItem = ItemStack(Material.RED_CONCRETE)
        val noMeta = noItem.itemMeta!!
        noMeta.setDisplayName("${ChatColor.RED}Buy NO Shares")
        noMeta.lore = listOf(
            "Price: ${"%.2f".format((1 - market.pYes()) * 100)}%",
            "",
            "Left Click: Buy 1 share",
            "Right Click: Buy 10 shares",
            "Shift+Click: Buy 100 shares"
        )
        noItem.itemMeta = noMeta
        inv.setItem(12, noItem)

        // Sell YES shares
        val sellYesItem = ItemStack(Material.LIME_STAINED_GLASS)
        val sellYesMeta = sellYesItem.itemMeta!!
        sellYesMeta.setDisplayName("${ChatColor.GREEN}Sell YES Shares")
        val position = markets.position(player.uniqueId, marketId)
        sellYesMeta.lore = listOf(
            "You own: ${position.yes} YES shares",
            "",
            "Left Click: Sell 1 share",
            "Right Click: Sell 10 shares",
            "Shift+Click: Sell all shares"
        )
        sellYesItem.itemMeta = sellYesMeta
        inv.setItem(14, sellYesItem)

        // Sell NO shares
        val sellNoItem = ItemStack(Material.RED_STAINED_GLASS)
        val sellNoMeta = sellNoItem.itemMeta!!
        sellNoMeta.setDisplayName("${ChatColor.RED}Sell NO Shares")
        sellNoMeta.lore = listOf(
            "You own: ${position.no} NO shares",
            "",
            "Left Click: Sell 1 share",
            "Right Click: Sell 10 shares",
            "Shift+Click: Sell all shares"
        )
        sellNoItem.itemMeta = sellNoMeta
        inv.setItem(16, sellNoItem)

        // Back button
        val backItem = ItemStack(Material.ARROW)
        val backMeta = backItem.itemMeta!!
        backMeta.setDisplayName("${ChatColor.YELLOW}Back to Hall")
        backItem.itemMeta = backMeta
        inv.setItem(22, backItem)

        // Position summary
        val positionItem = ItemStack(Material.PAPER)
        val positionMeta = positionItem.itemMeta!!
        positionMeta.setDisplayName("${ChatColor.BLUE}Your Position")
        positionMeta.lore = listOf(
            "YES Shares: ${position.yes}",
            "NO Shares: ${position.no}",
            "Current P&L: ${position.pnl} emeralds"
        )
        positionItem.itemMeta = positionMeta
        inv.setItem(18, positionItem)

        player.openInventory(inv)
        openMenus[player] = marketId
    }

    private fun createHallItem(hall: TradingHallManager.TradingHall, market: Market, playerId: java.util.UUID): ItemStack {
        val item = ItemStack(Material.PAPER)
        val meta = item.itemMeta!!
        
        val status = if (market.open) "${ChatColor.GREEN}●" else "${ChatColor.RED}●"
        val resolved = if (market.resolved != null) " ${ChatColor.GOLD}[RESOLVED]" else ""
        
        meta.setDisplayName("$status ${ChatColor.WHITE}${hall.id}$resolved")
        
        val position = markets.position(playerId, market.id)
        val hasPosition = position.yes > 0 || position.no > 0
        
        meta.lore = listOf(
            "${ChatColor.GRAY}${market.question}",
            "",
            "${ChatColor.YELLOW}YES: ${"%.1f".format(market.pYes() * 100)}%",
            "${ChatColor.YELLOW}NO: ${"%.1f".format((1 - market.pYes()) * 100)}%",
            "",
            if (hasPosition) {
                "${ChatColor.BLUE}Your Position: YES=${position.yes}, NO=${position.no}"
            } else {
                "${ChatColor.GRAY}No position"
            },
            "",
            "${ChatColor.WHITE}Click to trade"
        )
        
        item.itemMeta = meta
        return item
    }

    private fun createMarketItem(market: Market, playerId: java.util.UUID): ItemStack {
        val item = ItemStack(Material.PAPER)
        val meta = item.itemMeta!!
        
        val status = if (market.open) "${ChatColor.GREEN}●" else "${ChatColor.RED}●"
        val resolved = if (market.resolved != null) " ${ChatColor.GOLD}[RESOLVED]" else ""
        
        meta.setDisplayName("$status ${ChatColor.WHITE}${market.id}$resolved")
        
        val position = markets.position(playerId, market.id)
        val hasPosition = position.yes > 0 || position.no > 0
        
        meta.lore = listOf(
            "${ChatColor.GRAY}${market.question}",
            "",
            "${ChatColor.YELLOW}YES: ${"%.1f".format(market.pYes() * 100)}%",
            "${ChatColor.YELLOW}NO: ${"%.1f".format((1 - market.pYes()) * 100)}%",
            "",
            if (hasPosition) {
                "${ChatColor.BLUE}Your Position: YES=${position.yes}, NO=${position.no}"
            } else {
                "${ChatColor.GRAY}No position"
            },
            "",
            "${ChatColor.WHITE}Click to trade"
        )
        
        item.itemMeta = meta
        return item
    }

    @EventHandler
    fun onInventoryClick(event: InventoryClickEvent) {
        val player = event.whoClicked as? Player ?: return
        val title = event.view.title
        
        if (!title.startsWith("${ChatColor.GOLD}Trading Hall") && !title.startsWith("${ChatColor.GOLD}Market:")) return
        
        event.isCancelled = true
        val item = event.currentItem ?: return
        
        when {
            title.startsWith("${ChatColor.GOLD}Trading Halls") -> {
                handleHallOverviewClick(player, item, event)
            }
            title.startsWith("${ChatColor.GOLD}Market:") -> {
                handleMarketDetailClick(player, item, event)
            }
        }
    }

    private fun handleHallOverviewClick(player: Player, item: ItemStack, event: InventoryClickEvent) {
        when (item.type) {
            Material.EMERALD -> {
                // Refresh
                player.closeInventory()
                openHallOverview(player)
            }
            Material.PAPER -> {
                // Hall item - open market detail
                val hallId = item.itemMeta?.displayName?.replace("${ChatColor.GREEN}● ", "")?.replace("${ChatColor.RED}● ", "")?.replace(" ${ChatColor.GOLD}[RESOLVED]", "") ?: return
                val hall = plugin.tradingHallManager.getTradingHall(hallId) ?: return
                openMarketDetail(player, hall.marketId)
            }
            else -> {
                // Do nothing for other items
            }
        }
    }

    private fun handleMarketDetailClick(player: Player, item: ItemStack, event: InventoryClickEvent) {
        val marketId = openMenus[player] ?: return
        val market = markets.require(marketId)
        
        if (!market.open) {
            player.sendMessage("${ChatColor.RED}This market is closed!")
            return
        }
        
        val isShift = event.isShiftClick
        val isRightClick = event.isRightClick
        
        val quantity = when {
            isShift && isRightClick -> 100
            isShift -> 10
            isRightClick -> 10
            else -> 1
        }
        
        when (item.type) {
            Material.LIME_CONCRETE -> {
                // Buy YES
                val result = markets.buy(player.uniqueId, marketId, Side.YES, quantity)
                player.sendMessage("${ChatColor.GREEN}Bought $quantity YES shares for ${result.cost} emeralds")
                openMarketDetail(player, marketId) // Refresh
            }
            Material.RED_CONCRETE -> {
                // Buy NO
                val result = markets.buy(player.uniqueId, marketId, Side.NO, quantity)
                player.sendMessage("${ChatColor.GREEN}Bought $quantity NO shares for ${result.cost} emeralds")
                openMarketDetail(player, marketId) // Refresh
            }
            Material.LIME_STAINED_GLASS -> {
                // Sell YES
                val sellQuantity = if (isShift) markets.position(player.uniqueId, marketId).yes else quantity
                if (sellQuantity > 0) {
                    val result = markets.sell(player.uniqueId, marketId, Side.YES, sellQuantity)
                    player.sendMessage("${ChatColor.GREEN}Sold $sellQuantity YES shares for ${result.proceeds} emeralds")
                    openMarketDetail(player, marketId) // Refresh
                } else {
                    player.sendMessage("${ChatColor.RED}You don't have any YES shares to sell!")
                }
            }
            Material.RED_STAINED_GLASS -> {
                // Sell NO
                val sellQuantity = if (isShift) markets.position(player.uniqueId, marketId).no else quantity
                if (sellQuantity > 0) {
                    val result = markets.sell(player.uniqueId, marketId, Side.NO, sellQuantity)
                    player.sendMessage("${ChatColor.GREEN}Sold $sellQuantity NO shares for ${result.proceeds} emeralds")
                    openMarketDetail(player, marketId) // Refresh
                } else {
                    player.sendMessage("${ChatColor.RED}You don't have any NO shares to sell!")
                }
            }
            Material.ARROW -> {
                // Back to hall
                openHallOverview(player)
            }
            else -> {
                // Do nothing for other items
            }
        }
    }
}
