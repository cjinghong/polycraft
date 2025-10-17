package dev.cjinghong.mcpm

import dev.cjinghong.mcpm.core.Side
import org.bukkit.Bukkit
import org.bukkit.ChatColor
import org.bukkit.command.Command
import org.bukkit.command.CommandExecutor
import org.bukkit.command.CommandSender
import org.bukkit.entity.Player

class PmCommand(private val plugin: PredictionMarketPlugin) : CommandExecutor {
    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty()) return help(sender)
        return try {
            when (args[0].lowercase()) {
                "help" -> help(sender)
                "create" -> {
                    require(sender.hasPermission("pm.admin")) { "No permission" }
                    require(args.size >= 3) { "Usage: /pm create <id> <question...>" }
                    val id = args[1]
                    val question = args.drop(2).joinToString(" ")
                    plugin.markets.create(id, question)
                    sender.msg("Created market §e$id§r: $question")
                    true
                }
                "list" -> {
                    val list = plugin.markets.list()
                    if (list.isEmpty()) sender.msg("No markets yet.") else {
                        list.forEach { m ->
                            sender.msg("§e${m.id}§r: ${m.question} §7[open=${m.open}, pYes=${"%.3f".format(m.pYes())}]")
                        }
                    }
                    true
                }
                "price" -> {
                    require(args.size >= 2) { "Usage: /pm price <id>" }
                    val m = plugin.markets.require(args[1])
                    sender.msg("${m.question}\nOdds YES: §a${"%.2f".format(m.pYes()*100)}%§r | NO: §c${"%.2f".format((1-m.pYes())*100)}%")
                    true
                }
                "buy" -> {
                    require(sender is Player) { "Players only" }
                    require(args.size >= 4) { "Usage: /pm buy <id> <yes|no> <shares>" }
                    val id = args[1]
                    val side = Side.from(args[2])
                    val qty = args[3].toInt()
                    val receipt = plugin.markets.buy(sender.uniqueId, id, side, qty)
                    sender.msg("Bought $qty ${side.name} shares for §a${receipt.cost} emeralds§r (avg price ${"%.3f".format(receipt.avgPrice)}).")
                    true
                }
                "sell" -> {
                    require(sender is Player) { "Players only" }
                    require(args.size >= 4) { "Usage: /pm sell <id> <yes|no> <shares>" }
                    val id = args[1]
                    val side = Side.from(args[2])
                    val qty = args[3].toInt()
                    val receipt = plugin.markets.sell(sender.uniqueId, id, side, qty)
                    sender.msg("Sold $qty ${side.name} shares for §a${receipt.proceeds} emeralds§r (avg price ${"%.3f".format(receipt.avgPrice)}).")
                    true
                }
                "position" -> {
                    require(sender is Player) { "Players only" }
                    require(args.size >= 2) { "Usage: /pm position <id>" }
                    val p = plugin.markets.position(sender.uniqueId, args[1])
                    sender.msg("Your position in ${p.marketId}: YES=${p.yes}, NO=${p.no}, PnL=${p.pnl}")
                    true
                }
                "resolve" -> {
                    require(sender.hasPermission("pm.admin")) { "No permission" }
                    require(args.size >= 3) { "Usage: /pm resolve <id> <yes|no>" }
                    val market = plugin.markets.resolve(args[1], Side.from(args[2]))
                    Bukkit.getOnlinePlayers().forEach { it.sendMessage("§6[Market]§r ${market.question} resolved: §e${market.resolved}§r. Redeem with /pm redeem ${market.id}") }
                    true
                }
                "redeem" -> {
                    require(sender is Player) { "Players only" }
                    require(args.size >= 2) { "Usage: /pm redeem <id>" }
                    val payout = plugin.markets.redeem(sender.uniqueId, args[1])
                    sender.msg("Redeemed for §a$payout emeralds§r.")
                    true
                }
                else -> help(sender)
            }
        } catch (e: IllegalArgumentException) {
            sender.msg("§c${e.message}")
            true
        } catch (e: Exception) {
            sender.msg("§cError: ${e.message}")
            e.printStackTrace()
            true
        }
    }

    private fun help(s: CommandSender): Boolean {
        s.msg("""
            §6/pm create <id> <question...>§r – create market (admin)
            §6/pm list§r – list markets
            §6/pm price <id>§r – show odds
            §6/pm buy <id> <yes|no> <shares>§r – buy shares (pays emeralds)
            §6/pm sell <id> <yes|no> <shares>§r – sell shares (get emeralds)
            §6/pm position <id>§r – your position
            §6/pm resolve <id> <yes|no>§r – resolve market (admin)
            §6/pm redeem <id>§r – get payout after resolve
        """.trimIndent())
        return true
    }
}

private fun CommandSender.msg(s: String) = sendMessage(ChatColor.translateAlternateColorCodes('&', s))
