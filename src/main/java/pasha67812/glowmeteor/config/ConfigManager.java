package pasha67812.glowmeteor.config;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.bukkit.Material;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.plugin.java.JavaPlugin;

public final class ConfigManager {
    private final JavaPlugin plugin;
    private int intervalMinutes;
    private int warningSeconds;
    private int unlockSeconds;
    private int removalSeconds;
    private String worldName;
    private int minRadius;
    private int maxRadius;
    private int protectionRadius;
    private int craterRadius;
    private Material baseBlock;
    private Material accentBlock;
    private Material coreBlock;
    private Material chestBlock;
    private final List<LootEntry> lootEntries = new ArrayList<LootEntry>();

    public ConfigManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.reload();
    }

    public void reload() {
        this.plugin.saveDefaultConfig();
        this.plugin.reloadConfig();
        FileConfiguration config = this.plugin.getConfig();
        this.intervalMinutes = config.getInt("interval-minutes", 120);
        this.warningSeconds = config.getInt("warning-seconds", 120);
        this.unlockSeconds = config.getInt("unlock-seconds", 180);
        this.removalSeconds = config.getInt("removal-seconds", 120);
        this.worldName = config.getString("world", "world");
        this.minRadius = config.getInt("min-radius", 300);
        this.maxRadius = config.getInt("max-radius", 2000);
        this.protectionRadius = config.getInt("protection-radius", 18);
        this.craterRadius = config.getInt("structure.crater-radius", 3);
        this.baseBlock = Material.matchMaterial((String)config.getString("structure.base-block", "CRYING_OBSIDIAN"));
        if (this.baseBlock == null) {
            this.baseBlock = Material.CRYING_OBSIDIAN;
        }
        this.accentBlock = Material.matchMaterial((String)config.getString("structure.accent-block", "OBSIDIAN"));
        if (this.accentBlock == null) {
            this.accentBlock = Material.OBSIDIAN;
        }
        this.coreBlock = Material.matchMaterial((String)config.getString("structure.core-block", "RESPAWN_ANCHOR"));
        if (this.coreBlock == null) {
            this.coreBlock = Material.RESPAWN_ANCHOR;
        }
        this.chestBlock = Material.matchMaterial((String)config.getString("structure.chest-block", "ENDER_CHEST"));
        if (this.chestBlock == null) {
            this.chestBlock = Material.ENDER_CHEST;
        }
        this.lootEntries.clear();
        List<Map<?, ?>> items = config.getMapList("loot.items");
        for (Map<?, ?> map : items) {
            String matName = Objects.toString(map.get("material"), "STONE");
            Material mat = Material.matchMaterial((String)matName);
            if (mat == null) continue;
            Object minAmountObj = map.get("min-amount");
            int minAmount = minAmountObj != null ? Integer.parseInt(minAmountObj.toString()) : 1;
            Object maxAmountObj = map.get("max-amount");
            int maxAmount = maxAmountObj != null ? Integer.parseInt(maxAmountObj.toString()) : 1;
            Object chanceObj = map.get("chance");
            int chance = chanceObj != null ? Integer.parseInt(chanceObj.toString()) : 100;
            String name = (String)map.get("name");
            String action = (String)map.get("custom-action");
            ArrayList<String> lore = null;
            Object loreObj = map.get("lore");
            if (loreObj instanceof List) {
                lore = new ArrayList<String>();
                for (Object o : (List)loreObj) {
                    lore.add(Objects.toString(o));
                }
            }
            HashMap<Enchantment, Integer> enchants = new HashMap<Enchantment, Integer>();
            Object enchantsObj = map.get("enchants");
            if (enchantsObj instanceof Map) {
                Map<?, ?> enchantsMap = (Map<?, ?>)enchantsObj;
                for (Map.Entry<?, ?> entry : enchantsMap.entrySet()) {
                    String enchName = Objects.toString(entry.getKey());
                    Enchantment ench = Enchantment.getByName((String)enchName);
                    if (ench == null) continue;
                    enchants.put(ench, Integer.parseInt(Objects.toString(entry.getValue())));
                }
            }
            this.lootEntries.add(new LootEntry(mat, minAmount, maxAmount, chance, name, lore, enchants, action));
        }
    }

    public int getIntervalMinutes() {
        return this.intervalMinutes;
    }

    public int getWarningSeconds() {
        return this.warningSeconds;
    }

    public int getUnlockSeconds() {
        return this.unlockSeconds;
    }

    public int getRemovalSeconds() {
        return this.removalSeconds;
    }

    public String getWorldName() {
        return this.worldName;
    }

    public int getMinRadius() {
        return this.minRadius;
    }

    public int getMaxRadius() {
        return this.maxRadius;
    }

    public int getProtectionRadius() {
        return this.protectionRadius;
    }

    public int getCraterRadius() {
        return this.craterRadius;
    }

    public Material getBaseBlock() {
        return this.baseBlock;
    }

    public Material getAccentBlock() {
        return this.accentBlock;
    }

    public Material getCoreBlock() {
        return this.coreBlock;
    }

    public Material getChestBlock() {
        return this.chestBlock;
    }

    public List<LootEntry> getLootEntries() {
        return Collections.unmodifiableList(this.lootEntries);
    }

    public record LootEntry(Material material, int minAmount, int maxAmount, int chance, String name, List<String> lore, Map<Enchantment, Integer> enchants, String customAction) {
    }
}

