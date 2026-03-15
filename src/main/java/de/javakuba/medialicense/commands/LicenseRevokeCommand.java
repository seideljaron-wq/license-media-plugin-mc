package de.javakuba.medialicense.commands;

import de.javakuba.medialicense.MediaLicensePlugin;
import net.luckperms.api.LuckPerms;
import net.luckperms.api.LuckPermsProvider;
import net.luckperms.api.model.user.User;
import net.luckperms.api.node.types.InheritanceNode;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class LicenseRevokeCommand implements CommandExecutor {

    private static final String SUPERUSER = "javakuba";
    private final MediaLicensePlugin plugin;

    public LicenseRevokeCommand(MediaLicensePlugin plugin) {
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

            if (args.length < 1) {
                player.sendMessage("§e§l» §fUsage: §a/license-revoke §7<player> §f[reason]");
                return;
            }

            String targetName = args[0];
            String reason = args.length > 1
                ? String.join(" ", java.util.Arrays.copyOfRange(args, 1, args.length))
                : "No reason provided";

            plugin.getLicenseManager().revokeLicense(targetName, player.getName(), reason, result -> {
                if (!result.success) {
                    player.sendMessage("§c§l» §cFailed: §f" + result.message);
                    return;
                }

                // Remove Media rank via LuckPerms
                removeMediaRank(targetName);

                player.sendMessage("§a§l» §f✅ License revoked for §b" + targetName + "§f.");
                player.sendMessage("§a§l» §7Reason: §f" + reason);

                // Notify the target if they are online
                Player target = Bukkit.getPlayer(targetName);
                if (target != null) {
                    target.sendMessage("");
                    target.sendMessage("§c§l» 🚫 Your Media License has been revoked.");
                    target.sendMessage("§c§l» §7Reason: §f" + reason);
                    target.sendMessage("§c§l» §7Contact an admin if you believe this is a mistake.");
                    target.sendMessage("");
                }
            });
        });

        return true;
    }

    private void removeMediaRank(String playerName) {
        try {
            LuckPerms lp = LuckPermsProvider.get();
            Player online = Bukkit.getPlayer(playerName);

            if (online != null) {
                lp.getUserManager().loadUser(online.getUniqueId()).thenAccept(user -> {
                    user.data().clear(node -> node instanceof InheritanceNode in && in.getGroupName().equalsIgnoreCase("media"));
                    lp.getUserManager().saveUser(user);
                });
            } else {
                // Try by name (offline)
                lp.getUserManager().lookupUniqueId(playerName).thenAccept(uuid -> {
                    if (uuid == null) return;
                    lp.getUserManager().loadUser(uuid).thenAccept(user -> {
                        user.data().clear(node -> node instanceof InheritanceNode in && in.getGroupName().equalsIgnoreCase("media"));
                        lp.getUserManager().saveUser(user);
                    });
                });
            }
        } catch (Exception e) {
            plugin.getLogger().severe("LuckPerms error removing Media rank: " + e.getMessage());
        }
    }
}
