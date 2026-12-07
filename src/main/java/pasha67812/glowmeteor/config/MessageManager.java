package pasha67812.glowmeteor.config;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public final class MessageManager {
    private final JavaPlugin plugin;
    private final MiniMessage miniMessage;
    private YamlConfiguration config;

    public MessageManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.miniMessage = MiniMessage.miniMessage();
        this.reload();
    }

    public void reload() {
        File file = new File(this.plugin.getDataFolder(), "messages.yml");
        if (!file.exists()) {
            this.plugin.saveResource("messages.yml", false);
        }
        this.config = YamlConfiguration.loadConfiguration((File)file);
    }

    public Component getComponent(String path, Map<String, String> placeholders) {
        String raw = this.config.getString(path);
        if (raw == null) {
            return Component.empty();
        }
        String prefix = this.config.getString("prefix");
        if (prefix != null && raw.contains("<prefix>")) {
            raw = raw.replace("<prefix>", prefix);
        }
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                raw = raw.replace("{" + entry.getKey() + "}", entry.getValue());
            }
        }
        return this.miniMessage.deserialize(raw).decoration(TextDecoration.ITALIC, false);
    }

    public List<Component> getComponentList(String path, Map<String, String> placeholders) {
        List<String> list = this.config.getStringList(path);
        ArrayList<Component> components = new ArrayList<Component>(list.size());
        String prefix = this.config.getString("prefix");
        for (String raw : list) {
            if (prefix != null && raw.contains("<prefix>")) {
                raw = raw.replace("<prefix>", prefix);
            }
            if (placeholders != null) {
                for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                    raw = raw.replace("{" + entry.getKey() + "}", entry.getValue());
                }
            }
            components.add(this.miniMessage.deserialize(raw).decoration(TextDecoration.ITALIC, false));
        }
        return components;
    }

    public void send(CommandSender sender, String path) {
        this.send(sender, path, null);
    }

    public void send(CommandSender sender, String path, Map<String, String> placeholders) {
        if (this.config.isList(path)) {
            for (Component component : this.getComponentList(path, placeholders)) {
                sender.sendMessage(component);
            }
        } else {
            Component component = this.getComponent(path, placeholders);
            if (!component.equals(Component.empty())) {
                sender.sendMessage(component);
            }
        }
    }

    public void broadcast(String path) {
        this.broadcast(path, null);
    }

    public void broadcast(String path, Map<String, String> placeholders) {
        if (this.config.isList(path)) {
            for (Component component : this.getComponentList(path, placeholders)) {
                Bukkit.broadcast((Component)component);
            }
        } else {
            Component component = this.getComponent(path, placeholders);
            if (!component.equals(Component.empty())) {
                Bukkit.broadcast((Component)component);
            }
        }
    }
}

