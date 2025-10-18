package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.Side
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.command.TabCompleter
import org.bukkit.entity.Player

class TradingHallCommand(private val plugin: PredictionMarketPlugin) : CommandExecutor, TabCompleter {
    
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty()) return help(sender)
        
        return try {
            when (args[0].lowercase()) {
                "help" -> help(sender)
                "create" -> {
                    require(sender is Player) { "This command must be run by a player" }
                    require(sender.hasPermission("pm.admin")) { "No permission" }
                    require(args.size >= 3) { "Usage: /tradinghall create <hall-id> <question...>" }
                    
                    val hallId = args[1]
                    val question = args.drop(2).joinToString(" ")
                    val hall = plugin.tradingHallManager.createTradingHall(sender, hallId, question)
                    sender.msg("${ChatColor.GREEN}Trading Hall '$hallId' created successfully!")
                    true
                }
                "remove" -> {
                    require(sender.hasPermission("pm.admin")) { "No permission" }
                    require(args.size >= 2) { "Usage: /tradinghall remove <hall-id>" }
                    
                    val hallId = args[1]
                    if (plugin.tradingHallManager.removeTradingHall(hallId)) {
                        sender.msg("${ChatColor.GREEN}Trading Hall '$hallId' removed successfully!")
                    } else {
                        sender.msg("${ChatColor.RED}Trading Hall '$hallId' not found!")
                    }
                    true
                }
                "list" -> {
                    val halls = plugin.tradingHallManager.getAllTradingHalls()
                    if (halls.isEmpty()) {
                        sender.msg("${ChatColor.YELLOW}No trading halls found.")
                    } else {
                        sender.msg("${ChatColor.GOLD}Trading Halls:")
                        halls.forEach { (id, hall) ->
                            val market = plugin.markets.require(hall.marketId)
                            val status = if (market.open) "${ChatColor.GREEN}Open" else "${ChatColor.RED}Closed"
                            sender.msg("${ChatColor.YELLOW}- $id ${ChatColor.GRAY}at ${hall.center.x}, ${hall.center.y}, ${hall.center.z}")
                            sender.msg("${ChatColor.GRAY}  Market: ${market.question} $status")
                        }
                    }
                    true
                }
                "teleport", "tp" -> {
                    require(sender is Player) { "This command must be run by a player" }
                    require(args.size >= 2) { "Usage: /tradinghall tp <hall-id>" }
                    
                    val hallId = args[1]
                    val hall = plugin.tradingHallManager.getTradingHall(hallId)
                        ?: return error(sender, "Trading hall '$hallId' not found!")
                    
                    sender.teleport(hall.center)
                    sender.msg("${ChatColor.GREEN}Teleported to trading hall '$hallId'")
                    true
                }
                "resolve" -> {
                    require(sender.hasPermission("pm.admin")) { "No permission" }
                    require(args.size >= 3) { "Usage: /tradinghall resolve <hall-id> <YES|NO>" }
                    
                    val hallId = args[1]
                    val outcome = try {
                        Side.from(args[2])
                    } catch (e: Exception) {
                        return error(sender, "Outcome must be YES or NO")
                    }
                    
                    val hall = plugin.tradingHallManager.getTradingHall(hallId)
                        ?: return error(sender, "Trading hall '$hallId' not found!")
                    
                    val market = plugin.markets.require(hall.marketId)
                    if (!market.open) {
                        return error(sender, "Market is already closed!")
                    }
                    
                    plugin.markets.resolve(hall.marketId, outcome)
                    plugin.tradingHallManager.updateMarketDisplay(hall.marketId)
                    
                    sender.msg("${ChatColor.GREEN}Market resolved! Outcome: ${outcome}")
                    sender.msg("${ChatColor.YELLOW}Players can now redeem their winning shares.")
                    true
                }
                else -> help(sender)
            }
        } catch (e: IllegalArgumentException) {
            error(sender, e.message ?: "Invalid argument")
        } catch (e: Exception) {
            error(sender, "Error: ${e.message}")
            e.printStackTrace()
            true
        }
    }

    private fun help(sender: CommandSender): Boolean {
        sender.msg("""
            ${ChatColor.GOLD}Trading Hall Commands:
            ${ChatColor.YELLOW}/tradinghall create <hall-id> <question...>${ChatColor.WHITE} - Create a new trading hall with market
            ${ChatColor.YELLOW}/tradinghall remove <hall-id>${ChatColor.WHITE} - Remove a trading hall
            ${ChatColor.YELLOW}/tradinghall list${ChatColor.WHITE} - List all trading halls
            ${ChatColor.YELLOW}/tradinghall tp <hall-id>${ChatColor.WHITE} - Teleport to trading hall
            ${ChatColor.YELLOW}/tradinghall resolve <hall-id> <YES|NO>${ChatColor.WHITE} - Resolve a market with outcome
        """.trimIndent())
        return true
    }

    private fun error(sender: CommandSender, message: String): Boolean {
        sender.msg("${ChatColor.RED}$message")
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, alias: String, args: Array<out String>): List<String> {
        return when (args.size) {
            1 -> listOf("create", "remove", "list", "tp", "resolve", "help")
            2 -> when (args[0].lowercase()) {
                "remove", "tp", "resolve" -> plugin.tradingHallManager.getAllTradingHalls().keys.toList()
                else -> emptyList()
            }
            3 -> when (args[0].lowercase()) {
                "resolve" -> listOf("YES", "NO")
                else -> emptyList()
            }
            else -> emptyList()
        }
    }
}

private fun CommandSender.msg(s: String) = sendMessage(ChatColor.translateAlternateColorCodes('&', s))
