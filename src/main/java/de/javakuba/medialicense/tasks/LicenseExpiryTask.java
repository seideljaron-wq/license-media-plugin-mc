package de.javakuba.medialicense.tasks;

import de.javakuba.medialicense.MediaLicensePlugin;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Periodically checks all online players with the Media rank.
 * If their license has expired, removes the rank and notifies the API + player.
 *
 * Note: LuckPerms handles timed node expiry natively,
 * but this task also ensures the API is informed and the player is notified.
 */
public class LicenseExpiryTask extends BukkitRunnable {

    private final MediaLicensePlugin plugin;

    public LicenseExpiryTask(MediaLicensePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public void run() {
        try {
            LuckPerms lp = LuckPermsProvider.get();

            for (Player player : Bukkit.getOnlinePlayers()) {
                lp.getUserManager().loadUser(player.getUniqueId()).thenAccept(user -> {
                    boolean hasMedia = user.getNodes().stream()
                        .anyMatch(n -> n instanceof InheritanceNode in
                            && in.getGroupName().equalsIgnoreCase("media")
                            && n.hasExpiry()
                            && n.getExpiry() != null
                            && n.getExpiry().getEpochSecond() <= System.currentTimeMillis() / 1000);

                    if (hasMedia) {
                        // Remove expired media node
                        user.data().clear(n -> n instanceof InheritanceNode in
                            && in.getGroupName().equalsIgnoreCase("media")
                            && n.hasExpiry()
                            && n.getExpiry() != null
                            && n.getExpiry().getEpochSecond() <= System.currentTimeMillis() / 1000);
                        lp.getUserManager().saveUser(user);

                        // We don't know the key here, so send a best-effort report
                        plugin.getLicenseManager().reportExpired(player.getName(), "UNKNOWN", result -> {});

                        // Notify player in-game
                        Bukkit.getScheduler().runTask(plugin, () -> {
                            player.sendMessage("");
                            player.sendMessage("§e§l» ⌛ Your Media License has expired.");
                            player.sendMessage("§e§l» §fThe §bMedia §frank has been removed from your account.");
                            player.sendMessage("§e§l» §7Contact an admin to renew your license.");
                            player.sendMessage("");
                        });

                        plugin.getLogger().info("Removed expired Media rank from " + player.getName());
                    }
                });
            }
        } catch (Exception e) {
            plugin.getLogger().warning("LicenseExpiryTask error: " + e.getMessage());
        }
    }
}
