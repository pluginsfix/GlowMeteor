package pasha67812.glowmeteor.command;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import pasha67812.glowmeteor.config.ConfigManager;
import pasha67812.glowmeteor.config.MessageManager;
import pasha67812.glowmeteor.manager.MeteorManager;
import pasha67812.glowmeteor.model.ActiveMeteor;

public final class MeteorCommand
implements CommandExecutor,
TabCompleter {
    private final MeteorManager meteorManager;
    private final ConfigManager configManager;
    private final MessageManager messageManager;

    public MeteorCommand(MeteorManager meteorManager, ConfigManager configManager, MessageManager messageManager) {
        this.meteorManager = meteorManager;
        this.configManager = configManager;
        this.messageManager = messageManager;
    }

    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        String sub;
        if (args.length == 0) {
            if (sender.hasPermission("glowmeteor.admin")) {
                this.messageManager.send(sender, "admin-usage");
            } else {
                this.messageManager.send(sender, "command-usage");
            }
            return true;
        }
        switch (sub = args[0].toLowerCase()) {
            case "time": 
            case "delay": {
                ActiveMeteor active = this.meteorManager.getActiveMeteor();
                if (active != null) {
                    Map<String, String> placeholders = Map.of("x", String.valueOf(active.getCenterLocation().getBlockX()), "y", String.valueOf(active.getCenterLocation().getBlockY()), "z", String.valueOf(active.getCenterLocation().getBlockZ()), "time", String.valueOf(active.getUnlockCountdown()));
                    this.messageManager.send(sender, "broadcast-spawn", placeholders);
                    break;
                }
                String timeFormatted = this.meteorManager.formatTime(this.meteorManager.getSecondsUntilNextSpawn());
                this.messageManager.send(sender, "time-left", Map.of("time", timeFormatted));
                break;
            }
            case "gps": {
                if (!(sender instanceof Player)) {
                    this.messageManager.send(sender, "no-permission");
                    return true;
                }
                Player player = (Player)sender;
                ActiveMeteor active = this.meteorManager.getActiveMeteor();
                if (active == null) {
                    this.messageManager.send((CommandSender)player, "not-active");
                    return true;
                }
                Location loc = active.getCenterLocation();
                player.setCompassTarget(loc);
                Map<String, String> placeholders = Map.of("x", String.valueOf(loc.getBlockX()), "y", String.valueOf(loc.getBlockY()), "z", String.valueOf(loc.getBlockZ()));
                this.messageManager.send((CommandSender)player, "gps-set", placeholders);
                break;
            }
            case "start": {
                boolean started;
                if (!sender.hasPermission("glowmeteor.admin")) {
                    this.messageManager.send(sender, "no-permission");
                    return true;
                }
                Location loc = null;
                if (sender instanceof Player) {
                    Player player = (Player)sender;
                    if (args.length > 1 && "here".equalsIgnoreCase(args[1])) {
                        loc = player.getLocation();
                    }
                }
                if (started = this.meteorManager.forceStart(loc)) break;
                this.messageManager.send(sender, "already-active");
                break;
            }
            case "stop": {
                if (!sender.hasPermission("glowmeteor.admin")) {
                    this.messageManager.send(sender, "no-permission");
                    return true;
                }
                boolean stopped = this.meteorManager.forceStop();
                if (stopped) {
                    this.messageManager.send(sender, "stopped");
                    break;
                }
                this.messageManager.send(sender, "not-active");
                break;
            }
            case "clean": {
                if (!sender.hasPermission("glowmeteor.admin")) {
                    this.messageManager.send(sender, "no-permission");
                    return true;
                }
                this.meteorManager.purgeAllHolograms();
                this.messageManager.send(sender, "stopped");
                break;
            }
            case "reload": {
                if (!sender.hasPermission("glowmeteor.admin")) {
                    this.messageManager.send(sender, "no-permission");
                    return true;
                }
                this.configManager.reload();
                this.messageManager.reload();
                this.meteorManager.resetTimer();
                this.messageManager.send(sender, "reloaded");
                break;
            }
            default: {
                if (sender.hasPermission("glowmeteor.admin")) {
                    this.messageManager.send(sender, "admin-usage");
                    break;
                }
                this.messageManager.send(sender, "command-usage");
            }
        }
        return true;
    }

    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        ArrayList<String> completions = new ArrayList<String>();
        if (args.length == 1) {
            ArrayList<String> list = new ArrayList<String>();
            list.add("time");
            list.add("delay");
            list.add("gps");
            if (sender.hasPermission("glowmeteor.admin")) {
                list.add("start");
                list.add("stop");
                list.add("clean");
                list.add("reload");
            }
            for (String s : list) {
                if (!s.toLowerCase().startsWith(args[0].toLowerCase())) continue;
                completions.add(s);
            }
        } else if (args.length == 2 && "start".equalsIgnoreCase(args[0]) && sender.hasPermission("glowmeteor.admin") && "here".startsWith(args[1].toLowerCase())) {
            completions.add("here");
        }
        return completions;
    }
}

