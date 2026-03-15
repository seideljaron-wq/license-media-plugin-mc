package de.javakuba.medialicense.manager;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.javakuba.medialicense.MediaLicensePlugin;
import org.bukkit.configuration.file.FileConfiguration;

import java.io.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.function.Consumer;

public class LicenseManager {

    private final MediaLicensePlugin plugin;
    private final String apiBase;
    private final String apiSecret;

    public LicenseManager(MediaLicensePlugin plugin) {
        this.plugin = plugin;
        FileConfiguration cfg = plugin.getConfig();
        this.apiBase   = cfg.getString("api.url",    "http://localhost:3000");
        this.apiSecret = cfg.getString("api.secret", "changeme_secret");
    }

    // ─── Public API Methods ───────────────────────────────────────────────────

    public void redeemLicense(String licenseKey, String mcUsername, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("licenseKey", licenseKey);
        body.addProperty("mcUsername", mcUsername);
        postAsync("/api/redeem", body, callback);
    }

    public void revokeLicense(String mcUsername, String revokedBy, String reason, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername", mcUsername);
        body.addProperty("revokedBy",  revokedBy);
        body.addProperty("reason",     reason);
        postAsync("/api/revoke", body, callback);
    }

    public void blacklistAdd(String mcUsername, String blacklistedBy, String reason, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername",    mcUsername);
        body.addProperty("blacklistedBy", blacklistedBy);
        body.addProperty("reason",        reason);
        postAsync("/api/blacklist/add", body, callback);
    }

    public void blacklistRemove(String mcUsername, String removedBy, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername", mcUsername);
        body.addProperty("removedBy",  removedBy);
        postAsync("/api/blacklist/remove", body, callback);
    }

    public void addAdmin(String mcUsername, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername", mcUsername);
        postAsync("/api/admins/add", body, callback);
    }

    public void removeAdmin(String mcUsername, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername", mcUsername);
        postAsync("/api/admins/remove", body, callback);
    }

    public void reportExpired(String mcUsername, String licenseKey, Consumer<ApiResult> callback) {
        JsonObject body = new JsonObject();
        body.addProperty("mcUsername", mcUsername);
        body.addProperty("licenseKey", licenseKey);
        postAsync("/api/license/expired", body, callback);
    }

    public void checkActive(String mcUsername, Consumer<JsonObject> callback) {
        getAsync("/api/active/" + mcUsername, callback);
    }

    public void getAdmins(Consumer<JsonObject> callback) {
        getAsync("/api/admins", callback);
    }

    // ─── HTTP Helpers ─────────────────────────────────────────────────────────

    private void postAsync(String endpoint, JsonObject body, Consumer<ApiResult> callback) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                URL url = new URL(apiBase + endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("x-api-secret", apiSecret);
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(body.toString().getBytes(StandardCharsets.UTF_8));
                }

                String response = readResponse(conn);
                JsonObject json = JsonParser.parseString(response).getAsJsonObject();
                boolean success = json.has("success") && json.get("success").getAsBoolean();
                String message  = json.has("message") ? json.get("message").getAsString() : "No message.";

                plugin.getServer().getScheduler().runTask(plugin, () -> callback.accept(new ApiResult(success, message, json)));
            } catch (Exception e) {
                plugin.getLogger().severe("API error (" + endpoint + "): " + e.getMessage());
                plugin.getServer().getScheduler().runTask(plugin, () ->
                    callback.accept(new ApiResult(false, "API connection error: " + e.getMessage(), null)));
            }
        });
    }

    private void getAsync(String endpoint, Consumer<JsonObject> callback) {
        plugin.getServer().getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                URL url = new URL(apiBase + endpoint);
                HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setRequestProperty("x-api-secret", apiSecret);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                String response = readResponse(conn);
                JsonObject json = JsonParser.parseString(response).getAsJsonObject();
                plugin.getServer().getScheduler().runTask(plugin, () -> callback.accept(json));
            } catch (Exception e) {
                plugin.getLogger().severe("API GET error (" + endpoint + "): " + e.getMessage());
                plugin.getServer().getScheduler().runTask(plugin, () -> callback.accept(null));
            }
        });
    }

    private String readResponse(HttpURLConnection conn) throws IOException {
        InputStream is = conn.getResponseCode() < 400 ? conn.getInputStream() : conn.getErrorStream();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        }
    }

    // ─── Result Container ─────────────────────────────────────────────────────

    public static class ApiResult {
        public final boolean success;
        public final String message;
        public final JsonObject raw;

        public ApiResult(boolean success, String message, JsonObject raw) {
            this.success = success;
            this.message = message;
            this.raw = raw;
        }
    }
}
