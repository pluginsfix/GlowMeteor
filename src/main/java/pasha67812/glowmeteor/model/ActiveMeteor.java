package pasha67812.glowmeteor.model;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.HumanEntity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.SmallFireball;
import org.bukkit.entity.TextDisplay;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.metadata.MetadataValue;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.bukkit.util.Vector;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
import pasha67812.glowmeteor.config.ConfigManager;
import pasha67812.glowmeteor.config.MessageManager;
import pasha67812.glowmeteor.model.MeteorState;

public final class ActiveMeteor {
    private final JavaPlugin plugin;
    private final Location centerLocation;
    private final ConfigManager configManager;
    private final MessageManager messageManager;
    private final NamespacedKey certificateKey;
    private MeteorState state;
    private int unlockCountdown;
    private int removalCountdown;
    private int approachTimeoutSeconds;
    private boolean chestOpenedFirstTime;
    private int showerTicksCounter;
    private int skyAuraCounter;
    private boolean chunkTicketAcquired;
    private final Map<Block, BlockData> originalBlockData = new HashMap<Block, BlockData>();
    private final List<Block> craterBlocks = new ArrayList<Block>();
    private TextDisplay hologramDisplay;
    private BlockDisplay fallingDisplay;
    private BossBar bossBar;
    private Block chestBlock;
    private BukkitTask fallingTask;

    public ActiveMeteor(JavaPlugin plugin, Location centerLocation, ConfigManager configManager, MessageManager messageManager, NamespacedKey certificateKey) {
        this.plugin = plugin;
        this.centerLocation = centerLocation;
        this.configManager = configManager;
        this.messageManager = messageManager;
        this.certificateKey = certificateKey;
        this.state = MeteorState.WARNING;
        this.unlockCountdown = configManager.getUnlockSeconds();
        this.removalCountdown = configManager.getRemovalSeconds();
        this.approachTimeoutSeconds = 600;
        this.chestOpenedFirstTime = false;
        this.showerTicksCounter = 0;
        this.skyAuraCounter = 0;
        this.chunkTicketAcquired = false;
    }

    public void startAwaitingApproach() {
        this.state = MeteorState.AWAITING_APPROACH;
        this.acquireChunkTicket();
        this.initApproachingBossBar();
        Map<String, String> placeholders = Map.of("x", String.valueOf(this.centerLocation.getBlockX()), "y", String.valueOf(this.centerLocation.getBlockY()), "z", String.valueOf(this.centerLocation.getBlockZ()));
        this.messageManager.broadcast("broadcast-approaching", placeholders);
    }

    private void initApproachingBossBar() {
        Map<String, String> placeholders = Map.of("x", String.valueOf(this.centerLocation.getBlockX()), "y", String.valueOf(this.centerLocation.getBlockY()), "z", String.valueOf(this.centerLocation.getBlockZ()));
        Component title = this.messageManager.getComponent("bossbar-approaching", placeholders);
        this.bossBar = BossBar.bossBar((Component)title, (float)1.0f, (BossBar.Color)BossBar.Color.PURPLE, (BossBar.Overlay)BossBar.Overlay.PROGRESS);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(this.bossBar);
        }
    }

    public void startFallingSequence() {
        if (this.state == MeteorState.FALLING || this.state == MeteorState.LANDED || this.state == MeteorState.UNLOCKED) {
            return;
        }
        this.state = MeteorState.FALLING;
        this.acquireChunkTicket();
        World world = this.centerLocation.getWorld();
        if (world == null) {
            this.triggerImpact();
            return;
        }
        Location startLoc = this.centerLocation.clone().add(20.0, 68.0, 20.0);
        Vector trajectory = this.centerLocation.toVector().subtract(startLoc.toVector());
        Vector step = trajectory.clone().normalize().multiply(1.35);
        try {
            this.fallingDisplay = (BlockDisplay)world.spawn(startLoc, BlockDisplay.class, display -> {
                display.setBlock(Material.CRYING_OBSIDIAN.createBlockData());
                display.setPersistent(false);
                display.addScoreboardTag("glowmeteor_comet");
                display.setTransformation(new Transformation(new Vector3f(-1.0f, -1.0f, -1.0f), new AxisAngle4f(0.0f, 0.0f, 1.0f, 0.0f), new Vector3f(2.4f, 2.4f, 2.4f), new AxisAngle4f(0.0f, 0.0f, 1.0f, 0.0f)));
            });
        }
        catch (Throwable ignored) {
            this.fallingDisplay = null;
        }
        Location current = startLoc.clone();
        int[] ticks = new int[]{0};
        world.playSound(this.centerLocation, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 12.0f, 0.5f);
        world.playSound(this.centerLocation, Sound.ENTITY_WITHER_SPAWN, 10.0f, 0.4f);
        this.fallingTask = Bukkit.getScheduler().runTaskTimer((Plugin)this.plugin, () -> {
            if (this.state != MeteorState.FALLING) {
                if (this.fallingTask != null) {
                    this.fallingTask.cancel();
                    this.fallingTask = null;
                }
                return;
            }
            ++ticks[0];
            current.add(step);
            if (this.fallingDisplay != null && !this.fallingDisplay.isDead()) {
                this.fallingDisplay.teleport(current);
            }
            this.spawnParticleSafe(world, Particle.CAMPFIRE_COSY_SMOKE, current, 30, 0.8, 0.8, 0.8, 0.03);
            this.spawnParticleSafe(world, Particle.DRAGON_BREATH, current, 24, 0.7, 0.7, 0.7, 0.05);
            this.spawnParticleSafe(world, Particle.FLAME, current, 35, 0.6, 0.6, 0.6, 0.08);
            this.spawnParticleSafe(world, Particle.SOUL_FIRE_FLAME, current, 15, 0.5, 0.5, 0.5, 0.04);
            this.spawnParticleSafe(world, Particle.LAVA, current, 6, 0.4, 0.4, 0.4, 0.02);
            world.playSound(current, Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 4.0f, 0.5f);
            world.playSound(current, Sound.ENTITY_BLAZE_SHOOT, 3.0f, 0.6f);
            if (ticks[0] >= 200 || current.getY() <= this.centerLocation.getY() + 1.2 || current.distanceSquared(this.centerLocation) < 4.0) {
                if (this.fallingTask != null) {
                    this.fallingTask.cancel();
                    this.fallingTask = null;
                }
                if (this.fallingDisplay != null) {
                    this.fallingDisplay.remove();
                    this.fallingDisplay = null;
                }
                this.triggerImpact();
            }
        }, 1L, 1L);
    }

    public void triggerImpact() {
        this.state = MeteorState.LANDED;
        this.acquireChunkTicket();
        this.spawnStructure();
        this.spawnHologram();
        this.initBossBar();
        World world = this.centerLocation.getWorld();
        if (world != null) {
            world.strikeLightningEffect(this.centerLocation);
            world.playSound(this.centerLocation, Sound.ENTITY_GENERIC_EXPLODE, 15.0f, 0.6f);
            world.playSound(this.centerLocation, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 14.0f, 0.8f);
            world.playSound(this.centerLocation, Sound.ENTITY_WARDEN_SONIC_BOOM, 10.0f, 0.5f);
            world.playSound(this.centerLocation, Sound.BLOCK_RESPAWN_ANCHOR_SET_SPAWN, 10.0f, 0.5f);
            this.spawnParticleSafe(world, Particle.EXPLOSION_EMITTER, this.centerLocation.clone().add(0.0, 1.0, 0.0), 10, 0.0, 0.0, 0.0, 0.0);
            this.spawnParticleSafe(world, Particle.FLASH, this.centerLocation.clone().add(0.0, 2.0, 0.0), 4, 0.0, 0.0, 0.0, 0.0);
            this.spawnParticleSafe(world, Particle.LAVA, this.centerLocation.clone().add(0.0, 1.0, 0.0), 60, 4.0, 2.0, 4.0, 0.2);
            this.spawnParticleSafe(world, Particle.CAMPFIRE_COSY_SMOKE, this.centerLocation.clone().add(0.0, 1.0, 0.0), 50, 3.0, 2.0, 3.0, 0.05);
            for (Entity entity : world.getNearbyEntities(this.centerLocation, 14.0, 8.0, 14.0)) {
                Vector push;
                LivingEntity living;
                if (!(entity instanceof LivingEntity) || (living = (LivingEntity)entity) instanceof Display || !((push = living.getLocation().toVector().subtract(this.centerLocation.toVector())).lengthSquared() > 0.01)) continue;
                push.normalize().setY(0.6).multiply(1.8);
                living.setVelocity(push);
            }
        }
        Map<String, String> placeholders = Map.of("x", String.valueOf(this.centerLocation.getBlockX()), "y", String.valueOf(this.centerLocation.getBlockY()), "z", String.valueOf(this.centerLocation.getBlockZ()), "time", String.valueOf(this.configManager.getUnlockSeconds()));
        this.messageManager.broadcast("broadcast-spawn", placeholders);
    }

    private void acquireChunkTicket() {
        if (!this.chunkTicketAcquired && this.centerLocation.getWorld() != null) {
            this.centerLocation.getChunk().addPluginChunkTicket((Plugin)this.plugin);
            this.chunkTicketAcquired = true;
        }
    }

    private void releaseChunkTicket() {
        if (this.chunkTicketAcquired && this.centerLocation.getWorld() != null) {
            this.centerLocation.getChunk().removePluginChunkTicket((Plugin)this.plugin);
            this.chunkTicketAcquired = false;
        }
    }

    private void spawnStructure() {
        World world = this.centerLocation.getWorld();
        if (world == null) {
            return;
        }
        int cx = this.centerLocation.getBlockX();
        int cy = this.centerLocation.getBlockY();
        int cz = this.centerLocation.getBlockZ();
        int craterRadius = 6;
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int x = -craterRadius; x <= craterRadius; ++x) {
            for (int z = -craterRadius; z <= craterRadius; ++z) {
                Block fireBlock;
                double dist = Math.sqrt(x * x + z * z);
                if (dist > (double)craterRadius) continue;
                if (dist <= 4.5) {
                    int depth = (int)Math.round((1.0 - dist / 4.5) * 2.6);
                    for (int dy = 0; dy <= 6; ++dy) {
                        Block airBlock = world.getBlockAt(cx + x, cy + dy, cz + z);
                        this.saveOriginalBlock(airBlock);
                        if (airBlock.getType() == Material.AIR) continue;
                        airBlock.setType(Material.AIR, false);
                    }
                    for (int d = 0; d <= depth; ++d) {
                        Block digBlock = world.getBlockAt(cx + x, cy - d, cz + z);
                        this.saveOriginalBlock(digBlock);
                        if (digBlock.getType() == Material.AIR) continue;
                        digBlock.setType(Material.AIR, false);
                    }
                    int floorY = cy - depth - 1;
                    Block floorBlock = world.getBlockAt(cx + x, floorY, cz + z);
                    this.saveOriginalBlock(floorBlock);
                    Material floorMat = dist < 1.8 ? Material.RESPAWN_ANCHOR : (dist < 3.2 ? (random.nextBoolean() ? Material.CRYING_OBSIDIAN : Material.MAGMA_BLOCK) : (random.nextBoolean() ? Material.OBSIDIAN : Material.CRYING_OBSIDIAN));
                    floorBlock.setType(floorMat, false);
                    this.craterBlocks.add(floorBlock);
                    if (!(dist >= 2.0) || !(dist <= 4.2) || random.nextInt(100) >= 25 || (fireBlock = world.getBlockAt(cx + x, floorY + 1, cz + z)).getType() != Material.AIR) continue;
                    this.saveOriginalBlock(fireBlock);
                    fireBlock.setType(Material.FIRE, false);
                    continue;
                }
                Block rimSurface = world.getHighestBlockAt(cx + x, cz + z);
                this.saveOriginalBlock(rimSurface);
                int roll = random.nextInt(100);
                Material rimMat = roll < 40 ? Material.COBBLED_DEEPSLATE : (roll < 70 ? Material.BLACKSTONE : (roll < 85 ? Material.MAGMA_BLOCK : Material.BASALT));
                Block rimElevated = rimSurface.getRelative(0, 1, 0);
                this.saveOriginalBlock(rimElevated);
                rimElevated.setType(rimMat, false);
                this.craterBlocks.add(rimElevated);
                if (random.nextInt(100) >= 20 || (fireBlock = rimElevated.getRelative(0, 1, 0)).getType() != Material.AIR) continue;
                this.saveOriginalBlock(fireBlock);
                fireBlock.setType(Material.FIRE, false);
            }
        }
        this.spawnAsteroidCore(world, cx, cy, cz);
        Block chestPedestal = world.getBlockAt(cx, cy, cz);
        this.saveOriginalBlock(chestPedestal);
        chestPedestal.setType(Material.RESPAWN_ANCHOR, false);
        this.craterBlocks.add(chestPedestal);
        this.chestBlock = world.getBlockAt(cx, cy + 1, cz);
        this.saveOriginalBlock(this.chestBlock);
        this.chestBlock.setType(Material.CHEST, false);
        for (int dy = 2; dy <= 6; ++dy) {
            for (int dx = -1; dx <= 1; ++dx) {
                for (int dz = -1; dz <= 1; ++dz) {
                    Block air = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                    this.saveOriginalBlock(air);
                    if (air.getType() == Material.AIR) continue;
                    air.setType(Material.AIR, false);
                }
            }
        }
    }

    private void spawnAsteroidCore(World world, int cx, int cy, int cz) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int dx = -2; dx <= 2; ++dx) {
            for (int dy = -1; dy <= 1; ++dy) {
                for (int dz = -2; dz <= 2; ++dz) {
                    double dist;
                    if (dx == 0 && dz == 0 || dy == 1 && Math.abs(dx) <= 1 && Math.abs(dz) <= 1 || !((dist = Math.sqrt((double)(dx * dx) * 1.2 + (double)(dy * dy) * 1.5 + (double)(dz * dz) * 1.2)) <= 2.2)) continue;
                    Block block = world.getBlockAt(cx + dx, cy + dy, cz + dz);
                    this.saveOriginalBlock(block);
                    int roll = random.nextInt(100);
                    Material mat = roll < 45 ? Material.CRYING_OBSIDIAN : (roll < 70 ? Material.MAGMA_BLOCK : (roll < 88 ? Material.OBSIDIAN : (roll < 95 ? Material.GILDED_BLACKSTONE : Material.RESPAWN_ANCHOR)));
                    block.setType(mat, false);
                    this.craterBlocks.add(block);
                }
            }
        }
        for (int i = 0; i < 3; ++i) {
            int rz;
            int rx = random.nextBoolean() ? 2 : -2;
            Block crystalBlock = world.getBlockAt(cx + rx, cy + 1, cz + (rz = random.nextBoolean() ? 2 : -2));
            if (crystalBlock.getType() != Material.AIR) continue;
            this.saveOriginalBlock(crystalBlock);
            crystalBlock.setType(Material.AMETHYST_CLUSTER, false);
            this.craterBlocks.add(crystalBlock);
        }
    }

    private void saveOriginalBlock(Block block) {
        if (!this.originalBlockData.containsKey(block)) {
            this.originalBlockData.put(block, block.getBlockData().clone());
        }
    }

    private void spawnHologram() {
        World world = this.centerLocation.getWorld();
        if (world == null) {
            return;
        }
        this.purgeOrphanHolograms(world);
        Location holoLoc = this.chestBlock != null ? this.chestBlock.getLocation().clone().add(0.5, 1.85, 0.5) : this.centerLocation.clone().add(0.5, 2.7, 0.5);
        this.hologramDisplay = (TextDisplay)world.spawn(holoLoc, TextDisplay.class, display -> {
            display.setBillboard(Display.Billboard.CENTER);
            display.setViewRange(64.0f);
            display.setDefaultBackground(false);
            display.setBackgroundColor(Color.fromARGB((int)160, (int)45, (int)12, (int)65));
            display.text(this.buildHologramText());
            display.setPersistent(false);
            display.addScoreboardTag("glowmeteor_hologram");
        });
    }

    private void purgeOrphanHolograms(World world) {
        for (Entity entity : world.getNearbyEntities(this.centerLocation, 30.0, 30.0, 30.0)) {
            TextDisplay td;
            if (!(entity instanceof TextDisplay) || !(td = (TextDisplay)entity).getScoreboardTags().contains("glowmeteor_hologram")) continue;
            td.remove();
        }
    }

    private Component buildHologramText() {
        Map<String, String> placeholders = Map.of("time", String.valueOf(this.unlockCountdown));
        String path = this.state == MeteorState.UNLOCKED ? "hologram-unlocked-lines" : "hologram-lines";
        List<Component> lines = this.messageManager.getComponentList(path, placeholders);
        TextComponent result = Component.empty();
        for (int i = 0; i < lines.size(); ++i) {
            result = result.append(lines.get(i));
            if (i >= lines.size() - 1) continue;
            result = result.append((Component)Component.newline());
        }
        return result;
    }

    private void initBossBar() {
        Map<String, String> placeholders = Map.of("time", String.valueOf(this.unlockCountdown));
        Component title = this.messageManager.getComponent("bossbar-countdown", placeholders);
        this.bossBar = BossBar.bossBar((Component)title, (float)1.0f, (BossBar.Color)BossBar.Color.PURPLE, (BossBar.Overlay)BossBar.Overlay.NOTCHED_20);
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(this.bossBar);
        }
    }

    public void tick() {
        World world = this.centerLocation.getWorld();
        if (world == null) {
            return;
        }
        if (this.state == MeteorState.AWAITING_APPROACH) {
            --this.approachTimeoutSeconds;
            this.spawnApproachingSkyAura(world);
            boolean playerNearby = false;
            for (Player player : world.getPlayers()) {
                if (!(player.getLocation().distanceSquared(this.centerLocation) <= 484.0)) continue;
                playerNearby = true;
                break;
            }
            if (playerNearby || this.approachTimeoutSeconds <= 0) {
                this.startFallingSequence();
            }
            return;
        }
        if (this.state == MeteorState.LANDED) {
            --this.unlockCountdown;
            this.spawnAmbientParticles(world);
            ++this.showerTicksCounter;
            if (this.showerTicksCounter >= 5) {
                this.showerTicksCounter = 0;
                this.launchMiniMeteor(world);
            }
            float progress = Math.max(0.0f, Math.min(1.0f, (float)this.unlockCountdown / (float)this.configManager.getUnlockSeconds()));
            Map<String, String> placeholders = Map.of("time", String.valueOf(this.unlockCountdown));
            Component title = this.messageManager.getComponent("bossbar-countdown", placeholders);
            if (this.bossBar != null) {
                this.bossBar.name(title);
                this.bossBar.progress(progress);
            }
            this.updateOrRespawnHologram();
            if (this.unlockCountdown <= 0) {
                this.unlock();
            }
        } else if (this.state == MeteorState.UNLOCKED) {
            --this.removalCountdown;
            this.spawnUnlockedParticles(world);
            float progress = Math.max(0.0f, Math.min(1.0f, (float)this.removalCountdown / (float)this.configManager.getRemovalSeconds()));
            Map<String, String> placeholders = Map.of("time", String.valueOf(this.removalCountdown));
            Component title = this.messageManager.getComponent("bossbar-unlocked", placeholders);
            if (this.bossBar != null) {
                this.bossBar.name(title);
                this.bossBar.progress(progress);
            }
            this.updateOrRespawnHologram();
            if (this.removalCountdown <= 0) {
                this.state = MeteorState.REMOVED;
            }
        }
        this.updateBossBarViewers();
    }

    private void spawnApproachingSkyAura(World world) {
        ++this.skyAuraCounter;
        Location skyLoc = this.centerLocation.clone().add(0.0, 68.0, 0.0);
        this.spawnParticleSafe(world, Particle.DRAGON_BREATH, skyLoc, 12, 3.0, 1.0, 3.0, 0.02);
        this.spawnParticleSafe(world, Particle.REVERSE_PORTAL, skyLoc, 8, 2.5, 1.0, 2.5, 0.01);
        this.spawnParticleSafe(world, Particle.CAMPFIRE_COSY_SMOKE, skyLoc, 5, 2.0, 1.0, 2.0, 0.01);
        if (this.skyAuraCounter >= 10) {
            this.skyAuraCounter = 0;
            world.playSound(skyLoc, Sound.ENTITY_LIGHTNING_BOLT_THUNDER, 5.0f, 0.5f);
        }
    }

    private void updateOrRespawnHologram() {
        if (this.hologramDisplay != null && !this.hologramDisplay.isDead()) {
            this.hologramDisplay.text(this.buildHologramText());
        } else {
            this.spawnHologram();
        }
    }

    private void launchMiniMeteor(World world) {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        double angle = random.nextDouble() * 2.0 * Math.PI;
        double dist = random.nextDouble(2.0, 10.0);
        double targetX = this.centerLocation.getX() + dist * Math.cos(angle);
        double targetZ = this.centerLocation.getZ() + dist * Math.sin(angle);
        double targetY = world.getHighestBlockYAt((int)targetX, (int)targetZ);
        Location spawnLoc = new Location(world, targetX, targetY + 32.0, targetZ);
        Vector dir = new Vector((random.nextDouble() - 0.5) * 0.08, -1.2, (random.nextDouble() - 0.5) * 0.08);
        SmallFireball fireball = (SmallFireball)world.spawn(spawnLoc, SmallFireball.class, fb -> {
            fb.setDirection(dir);
            fb.setIsIncendiary(false);
            fb.setYield(0.0f);
            fb.setMetadata("meteorShower", (MetadataValue)new FixedMetadataValue((Plugin)this.plugin, (Object)true));
        });
        Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> {
            if (fireball.isValid()) {
                Location impact = fireball.getLocation();
                world.spawnParticle(Particle.EXPLOSION, impact, 3);
                world.spawnParticle(Particle.FLAME, impact, 12, 0.4, 0.4, 0.4, 0.05);
                world.spawnParticle(Particle.LAVA, impact, 6);
                world.playSound(impact, Sound.ENTITY_GENERIC_EXPLODE, 2.0f, 1.4f);
                fireball.remove();
            }
        }, 30L);
    }

    private void updateBossBarViewers() {
        if (this.bossBar == null) {
            return;
        }
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.showBossBar(this.bossBar);
        }
    }

    private void spawnAmbientParticles(World world) {
        Location partLoc = this.chestBlock != null ? this.chestBlock.getLocation().clone().add(0.5, 0.6, 0.5) : this.centerLocation.clone().add(0.5, 1.0, 0.5);
        this.spawnParticleSafe(world, Particle.PORTAL, partLoc, 24, 1.6, 1.0, 1.6, 0.05);
        this.spawnParticleSafe(world, Particle.DRAGON_BREATH, partLoc, 10, 1.2, 0.8, 1.2, 0.03);
        this.spawnParticleSafe(world, Particle.REVERSE_PORTAL, partLoc, 12, 1.2, 0.6, 1.2, 0.02);
        this.spawnParticleSafe(world, Particle.END_ROD, partLoc, 4, 0.6, 1.2, 0.6, 0.02);
        ThreadLocalRandom random = ThreadLocalRandom.current();
        for (int i = 0; i < 4; ++i) {
            if (this.craterBlocks.isEmpty()) continue;
            Block b = this.craterBlocks.get(random.nextInt(this.craterBlocks.size()));
            Location smokeLoc = b.getLocation().clone().add(0.5, 1.1, 0.5);
            this.spawnParticleSafe(world, Particle.CAMPFIRE_COSY_SMOKE, smokeLoc, 3, 0.2, 0.5, 0.2, 0.02);
        }
    }

    private void spawnUnlockedParticles(World world) {
        Location partLoc = this.chestBlock != null ? this.chestBlock.getLocation().clone().add(0.5, 0.8, 0.5) : this.centerLocation.clone().add(0.5, 1.2, 0.5);
        this.spawnParticleSafe(world, Particle.TOTEM_OF_UNDYING, partLoc, 18, 1.0, 1.0, 1.0, 0.1);
        this.spawnParticleSafe(world, Particle.END_ROD, partLoc, 8, 0.8, 1.2, 0.8, 0.05);
        this.spawnParticleSafe(world, Particle.REVERSE_PORTAL, partLoc, 14, 1.2, 0.6, 1.2, 0.03);
        this.spawnParticleSafe(world, Particle.FLASH, partLoc, 1, 0.0, 0.0, 0.0, 0.0);
    }

    public void unlock() {
        this.state = MeteorState.UNLOCKED;
        this.fillChestWithLoot();
        this.updateOrRespawnHologram();
        World world = this.centerLocation.getWorld();
        if (world != null) {
            world.playSound(this.centerLocation, Sound.BLOCK_RESPAWN_ANCHOR_DEPLETE, 3.5f, 1.0f);
            world.playSound(this.centerLocation, Sound.UI_TOAST_CHALLENGE_COMPLETE, 3.0f, 1.2f);
            this.spawnParticleSafe(world, Particle.EXPLOSION_EMITTER, this.centerLocation.clone().add(0.0, 1.5, 0.0), 4, 0.0, 0.0, 0.0, 0.0);
            this.spawnParticleSafe(world, Particle.FLASH, this.centerLocation.clone().add(0.0, 2.0, 0.0), 3, 0.0, 0.0, 0.0, 0.0);
        }
        this.messageManager.broadcast("broadcast-unlocked");
    }

    private void spawnParticleSafe(World world, Particle particle, Location loc, int count, double ox, double oy, double oz, double extra) {
        try {
            Class<?> dataType = particle.getDataType();
            if (dataType == Float.class) {
                world.spawnParticle(particle, loc, count, ox, oy, oz, extra, 1.0f);
            } else if (dataType == Color.class) {
                world.spawnParticle(particle, loc, count, ox, oy, oz, extra, Color.fromRGB(180, 90, 255));
            } else if (dataType == Void.class) {
                world.spawnParticle(particle, loc, count, ox, oy, oz, extra);
            }
        }
        catch (IllegalArgumentException ignored) {
            // Skip incompatible particle data on future server versions
        }
    }

    private void fillChestWithLoot() {
        BlockState blockState;
        if (this.chestBlock == null || !((blockState = this.chestBlock.getState()) instanceof Chest)) {
            return;
        }
        Chest chest = (Chest)blockState;
        Inventory inv = chest.getBlockInventory();
        inv.clear();
        List<ConfigManager.LootEntry> entries = this.configManager.getLootEntries();
        ThreadLocalRandom random = ThreadLocalRandom.current();
        MiniMessage miniMessage = MiniMessage.miniMessage();
        for (ConfigManager.LootEntry entry : entries) {
            if (random.nextInt(100) >= entry.chance()) continue;
            int amount = random.nextInt(entry.minAmount(), entry.maxAmount() + 1);
            ItemStack stack = new ItemStack(entry.material(), amount);
            ItemMeta meta = stack.getItemMeta();
            if (meta != null) {
                if (entry.name() != null && !entry.name().isEmpty()) {
                    meta.displayName(miniMessage.deserialize(entry.name()).decoration(TextDecoration.ITALIC, false));
                }
                if (entry.lore() != null && !entry.lore().isEmpty()) {
                    List<net.kyori.adventure.text.Component> loreComponents = new ArrayList<>();
                    for (String l : entry.lore()) {
                        loreComponents.add(miniMessage.deserialize(l).decoration(TextDecoration.ITALIC, false));
                    }
                    meta.lore(loreComponents);
                }
                if (entry.enchants() != null) {
                    for (Map.Entry<Enchantment, Integer> entry2 : entry.enchants().entrySet()) {
                        meta.addEnchant(entry2.getKey(), entry2.getValue(), true);
                    }
                }
                if (entry.customAction() != null) {
                    meta.getPersistentDataContainer().set(this.certificateKey, PersistentDataType.STRING, entry.customAction());
                }
                stack.setItemMeta(meta);
            }
            int slot = random.nextInt(inv.getSize());
            int attempts = 0;
            while (inv.getItem(slot) != null && attempts < 50) {
                slot = random.nextInt(inv.getSize());
                ++attempts;
            }
            inv.setItem(slot, stack);
        }
    }

    public void cleanup() {
        World world;
        if (this.fallingTask != null) {
            this.fallingTask.cancel();
            this.fallingTask = null;
        }
        if (this.fallingDisplay != null) {
            this.fallingDisplay.remove();
            this.fallingDisplay = null;
        }
        if (this.bossBar != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.hideBossBar(this.bossBar);
            }
            this.bossBar = null;
        }
        if (this.hologramDisplay != null) {
            this.hologramDisplay.remove();
            this.hologramDisplay = null;
        }
        if ((world = this.centerLocation.getWorld()) != null) {
            this.purgeOrphanHolograms(world);
        }
        if (this.chestBlock != null) {
            BlockState state = this.chestBlock.getState();
            if (state instanceof Chest) {
                Chest chest = (Chest)state;
                Inventory inv = chest.getBlockInventory();
                for (HumanEntity viewer : new ArrayList<>(inv.getViewers())) {
                    viewer.closeInventory();
                }
                inv.clear();
            }
            this.chestBlock = null;
        }
        for (Map.Entry<Block, BlockData> entry : this.originalBlockData.entrySet()) {
            entry.getKey().setBlockData(entry.getValue(), false);
        }
        this.originalBlockData.clear();
        this.craterBlocks.clear();
        this.releaseChunkTicket();
        this.state = MeteorState.REMOVED;
        this.messageManager.broadcast("broadcast-ended");
    }

    public boolean isInsideProtection(Location target) {
        double rad;
        if (target == null || target.getWorld() == null || !target.getWorld().equals((Object)this.centerLocation.getWorld())) {
            return false;
        }
        double distSq = this.centerLocation.distanceSquared(target);
        return distSq <= (rad = (double)this.configManager.getProtectionRadius()) * rad;
    }

    public boolean isChest(Block block) {
        return this.chestBlock != null && this.chestBlock.equals((Object)block);
    }

    public boolean isChestOpenedFirstTime() {
        return this.chestOpenedFirstTime;
    }

    public void setChestOpenedFirstTime(boolean chestOpenedFirstTime) {
        this.chestOpenedFirstTime = chestOpenedFirstTime;
    }

    public Location getCenterLocation() {
        return this.centerLocation;
    }

    public MeteorState getState() {
        return this.state;
    }

    public int getUnlockCountdown() {
        return this.unlockCountdown;
    }

    public int getRemovalCountdown() {
        return this.removalCountdown;
    }
}

