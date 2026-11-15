package com.bountysmp.judgment.combatitem;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class PearlRangeListener implements Listener {
    private final Plugin plugin;
    private final Supplier<CombatItemSettings> settings;
    private final Predicate<UUID> inCombat;
    private final NamespacedKey consumedPearl;
    private final Map<UUID, PendingRefund> pendingRefunds = new HashMap<>();

    public PearlRangeListener(Plugin plugin, Supplier<CombatItemSettings> settings, Predicate<UUID> inCombat) {
        this.plugin = plugin;
        this.settings = settings;
        this.inCombat = inCombat;
        this.consumedPearl = new NamespacedKey(plugin, "consumed-pearl");
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void recordConsumedPearl(PlayerLaunchProjectileEvent event) {
        if (!(event.getProjectile() instanceof EnderPearl pearl) || !event.shouldConsume()
            || event.getPlayer().getGameMode() == GameMode.CREATIVE) return;
        pearl.getPersistentDataContainer().set(consumedPearl, PersistentDataType.BYTE_ARRAY,
            event.getItemStack().asOne().serializeAsBytes());
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void enforceRange(PlayerTeleportEvent event) {
        if (event.getCause() != PlayerTeleportEvent.TeleportCause.ENDER_PEARL) return;
        CombatItemSettings rules = settings.get();
        double limit = rules.pearlRangeBlocks();
        if (limit == 0.0) return;
        Location from = event.getFrom();
        Location to = event.getTo();
        World world = from.getWorld();
        if (to == null || world == null || !world.equals(to.getWorld())) return;
        if (Math.hypot(from.getX() - to.getX(), from.getZ() - to.getZ()) <= limit) return;
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        if (rules.pearlRangeScope() == CombatItemScope.PVP_ONLY && !inCombat.test(playerId)) return;

        event.setCancelled(true);
        // Paper discards the impacting pearl synchronously with cause HIT after a cancelled teleport.
        PendingRefund refund = new PendingRefund(event, world);
        pendingRefunds.put(playerId, refund);
        Bukkit.getScheduler().runTask(plugin, () -> pendingRefunds.remove(playerId, refund));
        player.sendActionBar(Component.text("Pearl exceeds the "
            + BigDecimal.valueOf(limit).stripTrailingZeros().toPlainString() + "-block horizontal limit.", NamedTextColor.RED));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void refundDiscardedPearl(EntityRemoveEvent event) {
        if (event.getCause() != EntityRemoveEvent.Cause.HIT || !(event.getEntity() instanceof EnderPearl pearl)) return;
        UUID owner = pearl.getOwnerUniqueId();
        PendingRefund refund = pendingRefunds.get(owner);
        if (refund == null || !refund.world().equals(pearl.getWorld())) return;
        pendingRefunds.remove(owner);
        if (!refund.teleport().isCancelled()) return;
        byte[] item = pearl.getPersistentDataContainer().get(consumedPearl, PersistentDataType.BYTE_ARRAY);
        if (item == null) return;

        Player player = refund.teleport().getPlayer();
        for (ItemStack leftover : player.getInventory().addItem(ItemStack.deserializeBytes(item)).values()) {
            Location feet = player.getLocation();
            feet.getWorld().dropItem(feet, leftover, drop -> drop.setOwner(owner));
        }
    }

    private record PendingRefund(PlayerTeleportEvent teleport, World world) {}
}
