package de.javakuba.medialicense;

import de.javakuba.medialicense.commands.*;
import de.javakuba.medialicense.manager.LicenseManager;
import de.javakuba.medialicense.tasks.LicenseExpiryTask;
import org.bukkit.plugin.java.JavaPlugin;

public class MediaLicensePlugin extends JavaPlugin {

    private static MediaLicensePlugin instance;
    private LicenseManager licenseManager;

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();

        this.licenseManager = new LicenseManager(this);

        // Register commands
        getCommand("license-redeem").setExecutor(new LicenseRedeemCommand(this));
        getCommand("license-admin").setExecutor(new LicenseAdminCommand(this));
        getCommand("license-revoke").setExecutor(new LicenseRevokeCommand(this));
        getCommand("license-blacklist").setExecutor(new LicenseBlacklistCommand(this));

        // Start expiry check task every 60 seconds
        new LicenseExpiryTask(this).runTaskTimerAsynchronously(this, 60L, 1200L);

        getLogger().info("MediaLicense plugin enabled!");
    }

    @Override
    public void onDisable() {
        getLogger().info("MediaLicense plugin disabled.");
    }

    public static MediaLicensePlugin getInstance() { return instance; }
    public LicenseManager getLicenseManager() { return licenseManager; }
}
