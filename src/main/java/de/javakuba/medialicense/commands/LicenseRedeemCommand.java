package de.javakuba.medialicense.commands;

import de.javakuba.medialicense.MediaLicensePlugin;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.Node;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

public class LicenseRedeemCommand implements CommandExecutor {

    private final MediaLicensePlugin plugin;

    public LicenseRedeemCommand(MediaLicensePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }

        if (args.length < 1) {
            player.sendMessage("§e§l» §fUsage: §a/license-redeem §7<key>");
            return true;
        }

        String key = args[0].toUpperCase();
        String mcUsername = player.getName();

        player.sendMessage("§e§l» §7Validating your license key...");

        plugin.getLicenseManager().redeemLicense(key, mcUsername, result -> {
            if (!result.success) {
                player.sendMessage("§c§l» §cFailed: §f" + result.message);
                return;
            }

            // Assign Media rank via LuckPerms
            long expiresAt = result.raw.has("expiresAt") && !result.raw.get("expiresAt").isJsonNull()
                ? result.raw.get("expiresAt").getAsLong() : 0L;

            assignMediaRank(player, expiresAt);

            player.sendMessage("");
            player.sendMessage("§a§l» ✅ License successfully redeemed!");
            player.sendMessage("§a§l» §fYou now have the §b§lMedia §frank.");
            if (expiresAt > 0) {
                long secondsLeft = (expiresAt - System.currentTimeMillis()) / 1000;
                player.sendMessage("§a§l» §f⏳ Active for: §e" + formatSeconds(secondsLeft));
            } else {
                player.sendMessage("§a§l» §f⏳ Active for: §e♾ Lifetime");
            }
            player.sendMessage("");
        });

        return true;
    }

    private void assignMediaRank(Player player, long expiresAtMillis) {
        try {
            LuckPerms lp = LuckPermsProvider.get();
            CompletableFuture<User> userFuture = lp.getUserManager().loadUser(player.getUniqueId());

            userFuture.thenAccept(user -> {
                InheritanceNode.Builder nodeBuilder = InheritanceNode.builder("media");

                if (expiresAtMillis > 0) {
                    long secondsUntilExpiry = (expiresAtMillis - System.currentTimeMillis()) / 1000;
                    if (secondsUntilExpiry > 0) {
                        nodeBuilder.expiry(Duration.ofSeconds(secondsUntilExpiry));
                    }
                }

                Node node = nodeBuilder.build();
                user.data().add(node);
                lp.getUserManager().saveUser(user);

                plugin.getLogger().info("Assigned Media rank to " + player.getName()
                    + (expiresAtMillis > 0 ? " (expires: " + Instant.ofEpochMilli(expiresAtMillis) + ")" : " (lifetime)"));
            });
        } catch (Exception e) {
            plugin.getLogger().severe("LuckPerms error assigning Media rank: " + e.getMessage());
        }
    }

    private String formatSeconds(long seconds) {
        if (seconds <= 0) return "Expired";
        long days    = seconds / 86400;
        long hours   = (seconds % 86400) / 3600;
        long minutes = (seconds % 3600) / 60;
        if (days > 0)    return days + "d " + hours + "h";
        if (hours > 0)   return hours + "h " + minutes + "m";
        return minutes + "m";
    }
}
