package pasha67812.glowmeteor;

import org.bukkit.NamespacedKey;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.bukkit.event.Listener;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import pasha67812.glowmeteor.command.MeteorCommand;
import pasha67812.glowmeteor.config.ConfigManager;
import pasha67812.glowmeteor.config.MessageManager;
import pasha67812.glowmeteor.listener.MeteorProtectionListener;
import pasha67812.glowmeteor.manager.MeteorManager;

public final class GlowMeteor
extends JavaPlugin {
    private ConfigManager configManager;
    private MessageManager messageManager;
    private MeteorManager meteorManager;
    private NamespacedKey certificateKey;

    public void onEnable() {
        this.certificateKey = new NamespacedKey((Plugin)this, "glow_certificate");
        this.configManager = new ConfigManager(this);
        this.messageManager = new MessageManager(this);
        this.meteorManager = new MeteorManager(this, this.configManager, this.messageManager, this.certificateKey);
        this.meteorManager.purgeAllHolograms();
        MeteorCommand command = new MeteorCommand(this.meteorManager, this.configManager, this.messageManager);
        PluginCommand pluginCommand = this.getCommand("meteor");
        if (pluginCommand != null) {
            pluginCommand.setExecutor((CommandExecutor)command);
            pluginCommand.setTabCompleter((TabCompleter)command);
        }
        this.getServer().getPluginManager().registerEvents((Listener)new MeteorProtectionListener(this.meteorManager, this.messageManager, this.certificateKey), (Plugin)this);
        this.meteorManager.startTask();
    }

    public void onDisable() {
        if (this.meteorManager != null) {
            this.meteorManager.stopTask();
            this.meteorManager.purgeAllHolograms();
        }
    }

    public ConfigManager getConfigManager() {
        return this.configManager;
    }

    public MessageManager getMessageManager() {
        return this.messageManager;
    }

    public MeteorManager getMeteorManager() {
        return this.meteorManager;
    }

    public NamespacedKey getCertificateKey() {
        return this.certificateKey;
    }
}

