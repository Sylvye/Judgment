package com.bountysmp.judgment.gui;

import com.bountysmp.judgment.JudgmentPlugin;
import com.bountysmp.judgment.combatitem.CombatItemAction;
import com.bountysmp.judgment.combatitem.CombatItemScope;
import com.bountysmp.judgment.combatitem.CombatItemSettings;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.Component;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryAction;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryType;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

import java.util.HashSet;

import static org.junit.jupiter.api.Assertions.*;

class PearlSettingsGuiTest {
    @Test void opensEditsAndReturnsToPearlsMenuAndPersistsIndependentScopes() {
        ServerMock server = MockBukkit.mock();
        try {
            JudgmentPlugin plugin = MockBukkit.load(JudgmentPlugin.class);
            PlayerMock admin = server.addPlayer();
            admin.setOp(true);
            assertTrue(server.dispatchCommand(admin, "judgment settings"));
            click(server, admin, 14, ClickType.LEFT);
            click(server, admin, 13, ClickType.LEFT);
            assertInstanceOf(PearlMenuHolder.class, admin.getOpenInventory().getTopInventory().getHolder());
            click(server, admin, 13, ClickType.RIGHT);
            click(server, admin, 13, ClickType.LEFT);
            chat(server, admin, "Infinity");
            assertEquals(0.0, plugin.getConfig().getDouble(CombatItemSettings.PEARL_RANGE_BLOCKS_CONFIG));
            chat(server, admin, "24.5");
            assertInstanceOf(PearlMenuHolder.class, admin.getOpenInventory().getTopInventory().getHolder());

            click(server, admin, 15, ClickType.RIGHT);
            assertEquals("pvp", plugin.getConfig().getString("combat-item-scopes.ender-pearls"));
            click(server, admin, 15, ClickType.LEFT);
            chat(server, admin, "-1");
            chat(server, admin, "2.75");
            click(server, admin, 11, ClickType.LEFT);
            chat(server, admin, "cancel");
            assertInstanceOf(PearlMenuHolder.class, admin.getOpenInventory().getTopInventory().getHolder());
            click(server, admin, 11, ClickType.RIGHT);
            click(server, admin, 11, ClickType.LEFT);
            chat(server, admin, "-1");
            click(server, admin, 26, ClickType.LEFT);
            assertInstanceOf(CombatItemMenuHolder.class, admin.getOpenInventory().getTopInventory().getHolder());

            plugin.reloadConfig();
            CombatItemSettings rules = CombatItemSettings.fromConfig(plugin.getConfig(), plugin.getLogger());
            assertEquals(24.5, rules.pearlRangeBlocks());
            assertEquals(CombatItemScope.GLOBAL, rules.pearlRangeScope());
            assertEquals(2.75, rules.seconds(CombatItemAction.PEARLS_AFTER_MOBILITY));
            assertEquals(CombatItemScope.GLOBAL, rules.scope(CombatItemAction.PEARLS_AFTER_MOBILITY));
            assertEquals(-1.0, rules.seconds(CombatItemAction.ENDER_PEARLS));
            assertEquals(CombatItemScope.GLOBAL, rules.scope(CombatItemAction.ENDER_PEARLS));
        } finally {
            MockBukkit.unmock();
        }
    }

    @Test void windChargeMenuEditsCooldownBanAndScopeAndPersists() {
        ServerMock server = MockBukkit.mock();
        try {
            JudgmentPlugin plugin = MockBukkit.load(JudgmentPlugin.class);
            PlayerMock admin = server.addPlayer();
            admin.setOp(true);
            assertTrue(server.dispatchCommand(admin, "judgment settings"));
            click(server, admin, 14, ClickType.LEFT);
            assertEquals(org.bukkit.Material.WIND_CHARGE,
                admin.getOpenInventory().getTopInventory().getItem(24).getType());
            click(server, admin, 24, ClickType.RIGHT);
            click(server, admin, 24, ClickType.LEFT);
            chat(server, admin, "2.5");
            assertEquals(2.5, plugin.getConfig().getDouble("combat-item-cooldowns.wind-charges"));
            click(server, admin, 24, ClickType.LEFT);
            chat(server, admin, "-1");
            plugin.reloadConfig();
            CombatItemSettings rules = CombatItemSettings.fromConfig(plugin.getConfig(), plugin.getLogger());
            assertEquals(-1.0, rules.seconds(CombatItemAction.WIND_CHARGES));
            assertEquals(CombatItemScope.GLOBAL, rules.scope(CombatItemAction.WIND_CHARGES));
        } finally {
            MockBukkit.unmock();
        }
    }

    private static void click(ServerMock server, PlayerMock admin, int slot, ClickType type) {
        var event = new InventoryClickEvent(admin.getOpenInventory(), InventoryType.SlotType.CONTAINER,
            slot, type, InventoryAction.PICKUP_ALL);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
    }

    private static void chat(ServerMock server, PlayerMock admin, String message) {
        var event = new AsyncChatEvent(false, admin, new HashSet<>(), ChatRenderer.defaultRenderer(),
            Component.text(message), Component.text(message), null);
        server.getPluginManager().callEvent(event);
        assertTrue(event.isCancelled());
        server.getScheduler().performOneTick();
    }
}
