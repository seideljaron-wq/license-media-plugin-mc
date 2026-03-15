package de.javakuba.medialicense.commands;

import de.javakuba.medialicense.MediaLicensePlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LicenseAdminCommand implements CommandExecutor {

    private static final String SUPERUSER = "javakuba";
    private final MediaLicensePlugin plugin;

    public LicenseAdminCommand(MediaLicensePlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§cOnly players can use this command.");
            return true;
        }

        // Permission: only javakuba + players with admin flag
        plugin.getLicenseManager().getAdmins(adminsJson -> {
            boolean isAuthorized = player.getName().equalsIgnoreCase(SUPERUSER)
                || (adminsJson != null && adminsJson.has("admins")
                    && adminsJson.get("admins").getAsJsonArray().toString().toLowerCase()
                       .contains("\"" + player.getName().toLowerCase() + "\""));

            if (!isAuthorized) {
                player.sendMessage("§c§l» §cYou do not have permission to use this command.");
                return;
            }

            if (args.length < 2) {
                player.sendMessage("§e§l» §fUsage: §a/license-admin §7<add|remove> §f<player>");
                return;
            }

            String action = args[0].toLowerCase();
            String target = args[1];

            if (action.equals("add")) {
                plugin.getLicenseManager().addAdmin(target, result -> {
                    if (result.success) {
                        player.sendMessage("§a§l» §f✅ §b" + target + " §fhas been added as a §aLicense Admin§f.");
                    } else {
                        player.sendMessage("§c§l» §cFailed: §f" + result.message);
                    }
                });
            } else if (action.equals("remove")) {
                if (target.equalsIgnoreCase(SUPERUSER)) {
                    player.sendMessage("§c§l» §cYou cannot remove javakuba from admins.");
                    return;
                }
                plugin.getLicenseManager().removeAdmin(target, result -> {
                    if (result.success) {
                        player.sendMessage("§a§l» §f✅ §b" + target + " §fhas been removed from §cLicense Admins§f.");
                    } else {
                        player.sendMessage("§c§l» §cFailed: §f" + result.message);
                    }
                });
            } else {
                player.sendMessage("§e§l» §fUsage: §a/license-admin §7<add|remove> §f<player>");
            }
        });

        return true;
    }
}
