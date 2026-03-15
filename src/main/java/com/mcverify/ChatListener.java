package com.mcverify;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;

public class ChatListener implements Listener {

    private final MCVerifyPlugin plugin;
    private final BridgeClient   bridge;

    public ChatListener(MCVerifyPlugin plugin, BridgeClient bridge) {
        this.plugin = plugin;
        this.bridge = bridge;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player  = event.getPlayer();
        String name    = player.getName(); // clean username, no color codes
        String message = event.getMessage();
        String rank    = extractRank(player.getDisplayName());

        bridge.sendChat(name, rank, message);
    }

    /**
     * Strips all Minecraft color/format codes (§X) then extracts
     * the bracket prefix as the rank, e.g. "[Supervisor] Steve" → "Supervisor"
     */
    private static String extractRank(String displayName) {
        // Strip § color codes
        String clean = displayName.replaceAll("§[0-9a-fk-orA-FK-OR]", "").trim();

        if (clean.startsWith("[")) {
            int end = clean.indexOf("]");
            if (end > 1) {
                return clean.substring(1, end);
            }
        }

        // Some plugins use other formats like "Supervisor » Steve" — grab first word
        if (clean.contains(" ")) {
            // If display name differs from player name, first part might be rank
            // We'll just return empty if no bracket found to avoid false positives
        }

        return "";
    }
}
