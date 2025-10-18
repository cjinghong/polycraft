package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.MarketService
import org.bukkit.Material
import org.bukkit.event.EventHandler
import org.bukkit.event.Listener
import org.bukkit.event.player.PlayerJoinEvent

class TokenListener(private val markets: MarketService) : Listener {
    @EventHandler
    fun onJoin(e: PlayerJoinEvent) {
        // On first join, give a few emeralds to play with
        val p = e.player
        if (!p.hasPlayedBefore()) {
            p.inventory.addItem(org.bukkit.inventory.ItemStack(Material.EMERALD, 32))
            p.sendMessage("§6Welcome!§r You received 32 emeralds to try the prediction markets!")
            p.sendMessage("§eVisit trading halls to buy and sell shares on market predictions.")
        }
    }
}