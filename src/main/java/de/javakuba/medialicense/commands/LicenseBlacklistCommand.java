package de.javakuba.medialicense.commands;

import de.javakuba.medialicense.MediaLicensePlugin;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LicenseBlacklistCommand implements CommandExecutor {

    private static final String SUPERUSER = "javakuba";
    private final MediaLicensePlugin plugin;

    public LicenseBlacklistCommand(MediaLicensePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }

        plugin.getLicenseManager().getAdmins(adminsJson -> {
            boolean isAuthorized = player.getName().equalsIgnoreCase(SUPERUSER)
                || (adminsJson != null && adminsJson.has("admins")
                    && adminsJson.get("admins").getAsJsonArray().toString().toLowerCase()
                       .contains("\"" + player.getName().toLowerCase() + "\""));

            if (!isAuthorized) {
                player.sendMessage("§c§l» §cYou do not have permission to use this command.");
                return;
            }

            // /license-blacklist <add|remove> <player> [reason]
            if (args.length < 2) {
                player.sendMessage("§e§l» §fUsage: §a/license-blacklist §7<add|remove> §f<player> §7[reason]");
                return;
            }

            String action     = args[0].toLowerCase();
            String targetName = args[1];
            String reason     = args.length > 2
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 2, args.length))
                : "No reason provided";

            if (action.equals("add")) {
                plugin.getLicenseManager().blacklistAdd(targetName, player.getName(), reason, result -> {
                    if (!result.success) {
                        player.sendMessage("§c§l» §cFailed: §f" + result.message);
                        return;
                    }
                    player.sendMessage("§a§l» §f✅ §b" + targetName + " §fhas been §cblacklisted§f.");
                    player.sendMessage("§a§l» §7Reason: §f" + reason);

                    // Notify if online
                    Player target = Bukkit.getPlayer(targetName);
                    if (target != null) {
                        target.sendMessage("");
                        target.sendMessage("§4§l» ⛔ You have been blacklisted from the license system.");
                        target.sendMessage("§4§l» §7Reason: §f" + reason);
                        target.sendMessage("§4§l» §7You can no longer redeem licenses.");
                        target.sendMessage("");
                    }
                });

            } else if (action.equals("remove")) {
                plugin.getLicenseManager().blacklistRemove(targetName, player.getName(), result -> {
                    if (!result.success) {
                        player.sendMessage("§c§l» §cFailed: §f" + result.message);
                        return;
                    }
                    player.sendMessage("§a§l» §f✅ §b" + targetName + " §fhas been §aremoved from the blacklist§f.");

                    Player target = Bukkit.getPlayer(targetName);
                    if (target != null) {
                        target.sendMessage("");
                        target.sendMessage("§a§l» ✅ You have been removed from the license blacklist.");
                        target.sendMessage("§a§l» §fYou can now redeem licenses again.");
                        target.sendMessage("");
                    }
                });

            } else {
                player.sendMessage("§e§l» §fUsage: §a/license-blacklist §7<add|remove> §f<player> §7[reason]");
            }
        });

        return true;
    }
}
