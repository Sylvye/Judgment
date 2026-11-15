package com.bountysmp.judgment.combatitem;

import com.destroystokyo.paper.event.player.PlayerLaunchProjectileEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Item;
import org.bukkit.event.entity.EntityRemoveEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;
import org.mockbukkit.mockbukkit.world.WorldMock;

import static org.junit.jupiter.api.Assertions.*;

class PearlRangeListenerTest {
    private ServerMock server;
    private WorldMock world;
    private PlayerMock player;
    private CombatItemSettings rules;
    private boolean inCombat;

    @BeforeEach void setup() {
        server = MockBukkit.mock();
        world = server.addSimpleWorld("world");
        player = server.addPlayer("Thrower");
        player.teleport(new Location(world, 0, 64, 0));
        var plugin = MockBukkit.createMockPlugin();
        rules = CombatItemSettings.defaults().withPearlRange(5.0, CombatItemScope.PVP_ONLY);
        server.getPluginManager().registerEvents(new PearlRangeListener(plugin, () -> rules, ignored -> inCombat), plugin);
    }

    @AfterEach void cleanup() { MockBukkit.unmock(); }

    @Test void appliesHorizontalRangeAtImpactWithIndependentScope() {
        var beyond = new Location(world, 3, 100, 4.1);
        assertFalse(teleport(beyond).isCancelled());
        inCombat = true;
        assertFalse(teleport(new Location(world, 3, 240, 4)).isCancelled());
        assertTrue(teleport(beyond).isCancelled());
        assertFalse(teleport(new Location(server.addSimpleWorld("other"), 100, 64, 100)).isCancelled());
        assertFalse(teleport(beyond, PlayerTeleportEvent.TeleportCause.COMMAND).isCancelled());

        inCombat = false;
        rules = rules.withPearlRange(5.0, CombatItemScope.GLOBAL);
        assertTrue(teleport(beyond).isCancelled());
        rules = rules.withPearlRange(0.0, CombatItemScope.GLOBAL);
        assertFalse(teleport(beyond).isCancelled());
    }

    @Test void movingBeforeImpactChangesTheRangeAndRefundKeepsOriginalItem() {
        ItemStack original = new ItemStack(Material.ENDER_PEARL, 16);
        original.editMeta(meta -> meta.displayName(Component.text("Named Pearl")));
        EnderPearl first = launch(original, true);
        player.teleport(new Location(world, 8, 64, 0));
        inCombat = true;
        var destination = new Location(world, 10, 120, 0);
        assertFalse(teleport(destination).isCancelled());
        remove(first, EntityRemoveEvent.Cause.HIT);
        assertFalse(player.getInventory().contains(Material.ENDER_PEARL));

        EnderPearl second = launch(original, true);
        player.teleport(new Location(world, 0, 64, 0));
        assertTrue(teleport(destination).isCancelled());
        remove(second, EntityRemoveEvent.Cause.HIT);
        remove(second, EntityRemoveEvent.Cause.HIT);
        assertEquals(original.asOne(), player.getInventory().getItem(0));
    }

    @Test void creativeFreeAndUnmarkedPearlsAreIneligibleForRefund() {
        var destination = new Location(world, 10, 64, 0);
        inCombat = true;
        player.setGameMode(GameMode.CREATIVE);
        EnderPearl creative = launch(new ItemStack(Material.ENDER_PEARL), true);
        assertTrue(teleport(destination).isCancelled());
        remove(creative, EntityRemoveEvent.Cause.HIT);
        player.setGameMode(GameMode.SURVIVAL);
        EnderPearl free = launch(new ItemStack(Material.ENDER_PEARL), false);
        assertTrue(teleport(destination).isCancelled());
        remove(free, EntityRemoveEvent.Cause.HIT);
        EnderPearl unmarked = world.spawn(player.getLocation(), EnderPearl.class);
        unmarked.setShooter(player);
        assertTrue(teleport(destination).isCancelled());
        remove(unmarked, EntityRemoveEvent.Cause.HIT);
        assertFalse(player.getInventory().contains(Material.ENDER_PEARL));
        assertTrue(world.getEntitiesByClass(Item.class).isEmpty());
    }

    private EnderPearl launch(ItemStack item, boolean consume) {
        EnderPearl pearl = world.spawn(player.getLocation(), EnderPearl.class);
        pearl.setShooter(player);
        var event = new PlayerLaunchProjectileEvent(player, item, pearl);
        event.setShouldConsume(consume);
        server.getPluginManager().callEvent(event);
        return pearl;
    }

    private void remove(EnderPearl pearl, EntityRemoveEvent.Cause cause) {
        server.getPluginManager().callEvent(new EntityRemoveEvent(pearl, cause));
    }

    private PlayerTeleportEvent teleport(Location destination) {
        return teleport(destination, PlayerTeleportEvent.TeleportCause.ENDER_PEARL);
    }

    private PlayerTeleportEvent teleport(Location destination, PlayerTeleportEvent.TeleportCause cause) {
        var event = new PlayerTeleportEvent(player, player.getLocation(), destination, cause);
        server.getPluginManager().callEvent(event);
        return event;
    }
}
