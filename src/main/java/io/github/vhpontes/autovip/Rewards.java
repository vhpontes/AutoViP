package io.github.vhpontes.autovip;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.logging.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** Gives the rewards set in config.yml. Must be called on the server thread. */
final class Rewards {

    private final Logger logger;

    Rewards(Logger logger) {
        this.logger = logger;
    }

    /** XP and items go to the player; the commands run from the console. */
    void onRedeem(Player player, Settings settings) {
        if (settings.redeemXp() > 0) {
            player.giveExp(settings.redeemXp());
        }
        for (String entry : settings.redeemItems()) {
            ItemStack item = parseItem(entry);
            if (item == null) {
                continue;
            }
            Map<Integer, ItemStack> leftover = player.getInventory().addItem(item);
            leftover.values().forEach(stack ->
                    player.getWorld().dropItemNaturally(player.getLocation(), stack));
        }
        runCommands(settings.redeemCommands(), player.getName(), player.getUniqueId());
    }

    void onExpire(String playerName, UUID playerId, Settings settings) {
        runCommands(settings.expireCommands(), playerName, playerId);
    }

    private void runCommands(List<String> commands, String playerName, UUID playerId) {
        for (String command : commands) {
            String line = command
                    .replace("{player}", playerName)
                    .replace("{uuid}", playerId.toString());
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), line);
        }
    }

    /** Reads "MATERIAL:amount", for example "DIAMOND:5". */
    private ItemStack parseItem(String entry) {
        String[] parts = entry.split(":", 2);
        Material material = Material.matchMaterial(parts[0].trim());
        if (material == null || !material.isItem()) {
            logger.warning("Unknown item in rewards.on-redeem.items: " + entry);
            return null;
        }
        int amount = 1;
        if (parts.length == 2) {
            try {
                amount = Math.max(1, Integer.parseInt(parts[1].trim()));
            } catch (NumberFormatException e) {
                logger.warning("Invalid amount in rewards.on-redeem.items: " + entry);
                return null;
            }
        }
        return new ItemStack(material, amount);
    }
}
