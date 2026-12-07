package pasha67812.glowmeteor.listener;

import java.util.Map;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.Chest;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockBurnEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockFromToEvent;
import org.bukkit.event.block.BlockPistonExtendEvent;
import org.bukkit.event.block.BlockPistonRetractEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerBucketFillEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import pasha67812.glowmeteor.config.MessageManager;
import pasha67812.glowmeteor.manager.MeteorManager;
import pasha67812.glowmeteor.model.ActiveMeteor;
import pasha67812.glowmeteor.model.MeteorState;

public final class MeteorProtectionListener
implements Listener {
    private final MeteorManager meteorManager;
    private final MessageManager messageManager;
    private final NamespacedKey certificateKey;

    public MeteorProtectionListener(MeteorManager meteorManager, MessageManager messageManager, NamespacedKey certificateKey) {
        this.meteorManager = meteorManager;
        this.messageManager = messageManager;
        this.certificateKey = certificateKey;
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBlockBreak(BlockBreakEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            this.messageManager.send((CommandSender)event.getPlayer(), "protected-zone");
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBlockPlace(BlockPlaceEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            this.messageManager.send((CommandSender)event.getPlayer(), "protected-zone");
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBucketEmpty(PlayerBucketEmptyEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            this.messageManager.send((CommandSender)event.getPlayer(), "protected-zone");
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBucketFill(PlayerBucketFillEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            this.messageManager.send((CommandSender)event.getPlayer(), "protected-zone");
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBlockBurn(BlockBurnEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active != null && active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onBlockFromTo(BlockFromToEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active != null && active.isInsideProtection(event.getToBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onPistonExtend(BlockPistonExtendEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.getBlocks()) {
            if (active.isInsideProtection(block.getLocation()) || active.isInsideProtection(block.getRelative(event.getDirection()).getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onPistonRetract(BlockPistonRetractEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
            return;
        }
        for (Block block : event.getBlocks()) {
            if (active.isInsideProtection(block.getLocation())) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active != null && active.isInsideProtection(event.getBlock().getLocation())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onInventoryMoveItem(InventoryMoveItemEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        Location srcLoc = event.getSource().getLocation();
        Location dstLoc = event.getDestination().getLocation();
        if ((srcLoc != null && active.isInsideProtection(srcLoc)) || (dstLoc != null && active.isInsideProtection(dstLoc))) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH, ignoreCancelled=true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null || active.getState() == MeteorState.UNLOCKED) {
            return;
        }
        Location loc = event.getInventory().getLocation();
        if (loc != null && active.isChest(loc.getBlock())) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void onEntityExplode(EntityExplodeEvent event) {
        if (event.getEntity() != null && event.getEntity().hasMetadata("meteorShower")) {
            event.blockList().clear();
            event.setYield(0.0f);
            return;
        }
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active != null) {
            event.blockList().removeIf(b -> active.isInsideProtection(b.getLocation()));
        }
    }

    @EventHandler(priority=EventPriority.HIGH)
    public void onBlockExplode(BlockExplodeEvent event) {
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active != null) {
            event.blockList().removeIf(b -> active.isInsideProtection(b.getLocation()));
        }
    }

    @EventHandler(priority=EventPriority.HIGHEST)
    public void onPlayerInteract(PlayerInteractEvent event) {
        String action;
        ItemMeta meta;
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item != null && item.hasItemMeta() && (meta = item.getItemMeta()).getPersistentDataContainer().has(this.certificateKey, PersistentDataType.STRING) && "POINTS_50".equals(action = (String)meta.getPersistentDataContainer().get(this.certificateKey, PersistentDataType.STRING)) && (event.getAction() == Action.RIGHT_CLICK_AIR || event.getAction() == Action.RIGHT_CLICK_BLOCK)) {
            event.setCancelled(true);
            EquipmentSlot hand = event.getHand();
            if (hand == null) {
                return;
            }
            ItemStack handItem = player.getInventory().getItem(hand);
            if (handItem == null || handItem.getAmount() <= 0) {
                return;
            }
            if (handItem.getAmount() <= 1) {
                player.getInventory().setItem(hand, null);
            } else {
                handItem.setAmount(handItem.getAmount() - 1);
            }
            Bukkit.dispatchCommand((CommandSender)Bukkit.getConsoleSender(), (String)("p give " + player.getName() + " 50"));
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.2f);
            this.messageManager.send((CommandSender)player, "points-received");
            return;
        }
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }
        ActiveMeteor active = this.meteorManager.getActiveMeteor();
        if (active == null) {
            return;
        }
        if (active.isChest(block)) {
            if (active.getState() == MeteorState.LANDED) {
                event.setCancelled(true);
                Map<String, String> placeholders = Map.of("time", String.valueOf(active.getUnlockCountdown()));
                this.messageManager.send((CommandSender)player, "chest-locked", placeholders);
                player.playSound(player.getLocation(), Sound.BLOCK_CHEST_LOCKED, 1.0f, 1.0f);
            } else if (active.getState() == MeteorState.UNLOCKED) {
                BlockState blockState;
                event.setCancelled(true);
                if (!active.isChestOpenedFirstTime()) {
                    active.setChestOpenedFirstTime(true);
                    Map<String, String> placeholders = Map.of("player", player.getName());
                    this.messageManager.broadcast("chest-opened", placeholders);
                }
                if ((blockState = block.getState()) instanceof Chest) {
                    Chest chest = (Chest)blockState;
                    player.openInventory(chest.getBlockInventory());
                    player.playSound(player.getLocation(), Sound.BLOCK_CHEST_OPEN, 1.0f, 1.0f);
                }
            }
        }
    }
}

