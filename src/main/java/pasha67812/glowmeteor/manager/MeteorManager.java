package pasha67812.glowmeteor.manager;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.TextDisplay;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import pasha67812.glowmeteor.config.ConfigManager;
import pasha67812.glowmeteor.config.MessageManager;
import pasha67812.glowmeteor.model.ActiveMeteor;
import pasha67812.glowmeteor.model.MeteorState;

public final class MeteorManager {
    private final JavaPlugin plugin;
    private final ConfigManager configManager;
    private final MessageManager messageManager;
    private final NamespacedKey certificateKey;
    private ActiveMeteor activeMeteor;
    private int secondsUntilNextSpawn;
    private boolean warningSent;
    private BukkitTask task;

    public MeteorManager(JavaPlugin plugin, ConfigManager configManager, MessageManager messageManager, NamespacedKey certificateKey) {
        this.plugin = plugin;
        this.configManager = configManager;
        this.messageManager = messageManager;
        this.certificateKey = certificateKey;
        this.secondsUntilNextSpawn = configManager.getIntervalMinutes() * 60;
        this.warningSent = false;
    }

    public void startTask() {
        if (this.task != null) {
            this.task.cancel();
        }
        this.task = Bukkit.getScheduler().runTaskTimer((Plugin)this.plugin, this::tick, 20L, 20L);
    }

    public void stopTask() {
        if (this.task != null) {
            this.task.cancel();
            this.task = null;
        }
        if (this.activeMeteor != null) {
            this.activeMeteor.cleanup();
            this.activeMeteor = null;
        }
    }

    private void tick() {
        if (this.activeMeteor != null) {
            this.activeMeteor.tick();
            if (this.activeMeteor.getState() == MeteorState.REMOVED) {
                this.activeMeteor.cleanup();
                this.activeMeteor = null;
                this.resetTimer();
            }
            return;
        }
        --this.secondsUntilNextSpawn;
        if (this.secondsUntilNextSpawn <= this.configManager.getWarningSeconds() && !this.warningSent) {
            this.warningSent = true;
            String timeFormatted = this.formatTime(this.secondsUntilNextSpawn);
            this.messageManager.broadcast("broadcast-warning", Map.of("time", timeFormatted));
        }
        if (this.secondsUntilNextSpawn <= 0) {
            this.spawnMeteor(null);
        }
    }

    public boolean forceStart(Location location) {
        if (this.activeMeteor != null) {
            return false;
        }
        this.spawnMeteor(location);
        return true;
    }

    public boolean forceStop() {
        if (this.activeMeteor == null) {
            return false;
        }
        this.activeMeteor.cleanup();
        this.activeMeteor = null;
        this.resetTimer();
        return true;
    }

    private void spawnMeteor(Location specificLocation) {
        Location targetLoc = specificLocation;
        if (targetLoc == null) {
            World world = Bukkit.getWorld((String)this.configManager.getWorldName());
            if (world == null) {
                world = (World)Bukkit.getWorlds().get(0);
            }
            targetLoc = this.findSafeGroundLocation(world);
        }
        this.activeMeteor = new ActiveMeteor(this.plugin, targetLoc, this.configManager, this.messageManager, this.certificateKey);
        this.warningSent = false;
        if (specificLocation != null) {
            this.activeMeteor.startFallingSequence();
        } else {
            this.activeMeteor.startAwaitingApproach();
        }
    }

    private Location findSafeGroundLocation(World world) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int minR = this.configManager.getMinRadius();
        int maxR = Math.max(minR + 1, this.configManager.getMaxRadius());
        for (int attempts = 0; attempts < 50; ++attempts) {
            int z;
            int y;
            double angle;
            int dist = random.nextInt(minR, maxR);
            int x = (int)((double)dist * Math.cos(angle = random.nextDouble() * 2.0 * Math.PI));
            Block ground = world.getBlockAt(x, (y = world.getHighestBlockYAt(x, z = (int)((double)dist * Math.sin(angle)))) - 1, z);
            Material mat = ground.getType();
            if (mat == Material.WATER || mat == Material.LAVA || !mat.isSolid() || ground.getState() instanceof org.bukkit.block.TileState) continue;
            return new Location(world, (double)x, (double)y, (double)z);
        }
        return new Location(world, 100.0, (double)world.getHighestBlockYAt(100, 100), 100.0);
    }

    public void purgeAllHolograms() {
        for (World world : Bukkit.getWorlds()) {
            for (TextDisplay display : world.getEntitiesByClass(TextDisplay.class)) {
                String plain;
                if (display.getScoreboardTags().contains("glowmeteor_hologram")) {
                    display.remove();
                    continue;
                }
                Component text = display.text();
                if (text == null || !(plain = PlainTextComponentSerializer.plainText().serialize(text)).contains("\u041c\u0415\u0422\u0415\u041e\u0420\u0418\u0422 \u0421\u0412\u0415\u0422\u0410") && !plain.contains("GLOWMINE EVENT")) continue;
                display.remove();
            }
        }
    }

    public void resetTimer() {
        this.secondsUntilNextSpawn = this.configManager.getIntervalMinutes() * 60;
        this.warningSent = false;
    }

    public String formatTime(int totalSeconds) {
        if (totalSeconds < 60) {
            return totalSeconds + " \u0441\u0435\u043a.";
        }
        int minutes = totalSeconds / 60;
        int seconds = totalSeconds % 60;
        if (seconds == 0) {
            return minutes + " \u043c\u0438\u043d.";
        }
        return minutes + " \u043c\u0438\u043d. " + seconds + " \u0441\u0435\u043a.";
    }

    public ActiveMeteor getActiveMeteor() {
        return this.activeMeteor;
    }

    public int getSecondsUntilNextSpawn() {
        return this.secondsUntilNextSpawn;
    }
}

