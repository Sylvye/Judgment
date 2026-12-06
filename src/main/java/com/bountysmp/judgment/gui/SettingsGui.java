package com.bountysmp.judgment.gui;

import com.bountysmp.judgment.combatitem.CombatItemAction;
import com.bountysmp.judgment.combatitem.CombatItemScope;
import com.bountysmp.judgment.combatitem.CombatItemSettings;
import com.bountysmp.judgment.config.JudgmentSettings;
import com.bountysmp.judgment.enchantment.EnchantmentSettings;
import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import com.bountysmp.judgment.pvp.PvpSettings;
import com.bountysmp.judgment.util.DurationParser;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.CrossbowMeta;
import org.bukkit.plugin.Plugin;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.LongConsumer;
import java.util.function.Supplier;

public final class SettingsGui {
    private static final int MODULE_SIZE = 27;
    private static final int COMBAT_RULES_SIZE = 54;
    private static final int BACK_SLOT = 26;
    private static final int MAIN_COMBAT_LOG_SLOT = 10;
    private static final int MAIN_PVP_TAGS_SLOT = 12;
    private static final int MAIN_COMBAT_RULES_SLOT = 14;
    private static final int MAIN_ENCHANTMENTS_SLOT = 16;
    private static final int ENCHANTMENTS_PER_PAGE = 45;
    private static final int COMBAT_TAG_SLOT = 10;
    private static final int PROMPT_TIMEOUT_SLOT = 12;
    private static final int MODE_SLOT = 14;
    private static final int COMBAT_TIMER_BAR_SLOT = 16;
    private static final int INVISIBLE_KILLER_SLOT = 22;
    private static final int PVP_DEFAULT_SLOT = 10;
    private static final int PVP_COOLDOWN_SLOT = 12;
    private static final int PVP_DELAY_SLOT = 14;
    private static final int PVP_END_LOCK_SLOT = 16;
    private static final int PVP_NETHER_LOCK_SLOT = 22;
    private static final int PVP_DAMAGE_PROTECTION_SLOT = 20;
    private static final int PVP_MODULE_SLOT = 4;
    private static final int COMBAT_RULE_BOSS_BAR_SLOT = 4;
    private static final int COMBAT_RULE_BACK_SLOT = 49;
    private static final int COMBAT_RULE_PEARLS_SLOT = 13;
    private static final int PEARL_COOLDOWN_SLOT = 11;
    private static final int PEARL_RANGE_SLOT = 13;
    private static final int PEARL_MOBILITY_SLOT = 15;
    private static final String PEARL_RANGE_PROMPT = "Enter a nonnegative distance in blocks, 0 for unlimited, or cancel.";
    private static final String PEARL_MOBILITY_PROMPT = "Enter a nonnegative cooldown in seconds, 0 to disable, or cancel.";
    private static final CombatItemAction[] MANAGED_ACTIONS = {
        CombatItemAction.ELYTRA, CombatItemAction.FIREWORKS, CombatItemAction.MACE_SMASH, CombatItemAction.RIPTIDE, CombatItemAction.LUNGE,
        CombatItemAction.FIREWORK_CROSSBOWS, CombatItemAction.HARMING_ARROWS, CombatItemAction.WIND_CHARGES
    };
    private static final int[] MANAGED_SLOTS = {11, 12, 14, 15, 16, 22, 23, 24};
    private static final CombatItemAction[] EXPLOSIVE_ACTIONS = {
        CombatItemAction.TNT, CombatItemAction.TNT_MINECARTS, CombatItemAction.BEDS,
        CombatItemAction.RESPAWN_ANCHORS, CombatItemAction.END_CRYSTALS
    };
    private static final int[] EXPLOSIVE_SLOTS = {29, 30, 31, 32, 33};

    private final Plugin plugin;
    private final Supplier<JudgmentSettings> settingsSupplier;
    private final LongConsumer combatTagUpdater;
    private final LongConsumer promptTimeoutUpdater;
    private final Consumer<Boolean> invisibleKillerUpdater;
    private final Supplier<PvpSettings> pvpSettings;
    private final Consumer<PvpSettings> pvpUpdater;
    private final Supplier<CombatItemSettings> combatItemSettings;
    private final BiConsumer<CombatItemAction, Double> combatItemUpdater;
    private final BiConsumer<CombatItemAction, CombatItemScope> combatItemScopeUpdater;
    private final BiConsumer<Double, CombatItemScope> pearlRangeUpdater;
    private final BiConsumer<CombatItemAction, Double> damageModifierUpdater;
    private final Consumer<Boolean> requireLandingUpdater;
    private final Consumer<Boolean> itemCooldownBossBarUpdater;
    private final Consumer<Boolean> combatTimerBossBarUpdater;
    private final Supplier<EnchantmentSettings> enchantmentSettings;
    private final Consumer<EnchantmentSettings> enchantmentUpdater;
    private final Map<UUID, PendingEdit> pendingEdits = new ConcurrentHashMap<>();

    public SettingsGui(Plugin plugin, Supplier<JudgmentSettings> settingsSupplier,
                       LongConsumer combatTagUpdater, LongConsumer promptTimeoutUpdater,
                       Consumer<Boolean> invisibleKillerUpdater, Supplier<PvpSettings> pvpSettings,
                       Consumer<PvpSettings> pvpUpdater,
                       Supplier<CombatItemSettings> combatItemSettings,
                       BiConsumer<CombatItemAction, Double> combatItemUpdater,
                       BiConsumer<CombatItemAction, CombatItemScope> combatItemScopeUpdater,
                       BiConsumer<Double, CombatItemScope> pearlRangeUpdater,
                       BiConsumer<CombatItemAction, Double> damageModifierUpdater,
                       Consumer<Boolean> requireLandingUpdater,
                       Consumer<Boolean> itemCooldownBossBarUpdater,
                       Consumer<Boolean> combatTimerBossBarUpdater,
                       Supplier<EnchantmentSettings> enchantmentSettings,
                       Consumer<EnchantmentSettings> enchantmentUpdater) {
        this.plugin = plugin;
        this.settingsSupplier = settingsSupplier;
        this.combatTagUpdater = combatTagUpdater;
        this.promptTimeoutUpdater = promptTimeoutUpdater;
        this.invisibleKillerUpdater = invisibleKillerUpdater;
        this.pvpSettings = pvpSettings;
        this.pvpUpdater = pvpUpdater;
        this.combatItemSettings = combatItemSettings;
        this.combatItemUpdater = combatItemUpdater;
        this.combatItemScopeUpdater = combatItemScopeUpdater;
        this.pearlRangeUpdater = pearlRangeUpdater;
        this.damageModifierUpdater = damageModifierUpdater;
        this.requireLandingUpdater = requireLandingUpdater;
        this.itemCooldownBossBarUpdater = itemCooldownBossBarUpdater;
        this.combatTimerBossBarUpdater = combatTimerBossBarUpdater;
        this.enchantmentSettings = enchantmentSettings;
        this.enchantmentUpdater = enchantmentUpdater;
    }

    public void open(Player admin) {
        if (!authorized(admin)) return;
        SettingsMenuHolder holder = new SettingsMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, MODULE_SIZE,
            Component.text("Judgment Settings", NamedTextColor.GOLD));
        holder.setInventory(inventory);
        inventory.setItem(MAIN_COMBAT_LOG_SLOT, GuiItems.namedItem(Material.CLOCK,
            Component.text("CombatLog", NamedTextColor.YELLOW),
            List.of(Component.text("Combat tags, prompts, punishment, and display settings."), Component.text("Click to open."))));
        inventory.setItem(MAIN_PVP_TAGS_SLOT, GuiItems.namedItem(Material.IRON_SWORD,
            Component.text("PvP Tags", NamedTextColor.RED),
            List.of(Component.text("PvP defaults, waits, and dimension locks."), Component.text("Click to open."))));
        inventory.setItem(MAIN_COMBAT_RULES_SLOT, GuiItems.namedItem(Material.NETHERITE_SWORD,
            Component.text("Combat Rules", NamedTextColor.DARK_RED),
            List.of(Component.text("Managed abilities, explosives, cooldowns, and damage."), Component.text("Click to open."))));
        inventory.setItem(MAIN_ENCHANTMENTS_SLOT, GuiItems.namedItem(Material.ENCHANTING_TABLE,
            Component.text("Enchantment Rules", NamedTextColor.AQUA),
            List.of(Component.text("Global gear enchantment bans and maximum levels."), Component.text("Click to open."))));
        admin.openInventory(inventory);
    }

    public void openEnchantments(Player admin, int requestedPage) {
        if (!authorized(admin)) return;
        var registry = RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT);
        List<NamespacedKey> all = registry.stream().map(org.bukkit.enchantments.Enchantment::getKey)
            .sorted(java.util.Comparator.comparing(NamespacedKey::toString)).toList();
        int pages = Math.max(1, (all.size() + ENCHANTMENTS_PER_PAGE - 1) / ENCHANTMENTS_PER_PAGE);
        int page = Math.max(0, Math.min(requestedPage, pages - 1));
        int start = page * ENCHANTMENTS_PER_PAGE;
        List<NamespacedKey> entries = all.subList(start, Math.min(start + ENCHANTMENTS_PER_PAGE, all.size()));
        EnchantmentMenuHolder holder = new EnchantmentMenuHolder(page, entries);
        Inventory inventory = Bukkit.createInventory(holder, 54,
            Component.text("Enchantment Rules " + (page + 1) + "/" + pages, NamedTextColor.AQUA));
        holder.setInventory(inventory);
        EnchantmentSettings settings = enchantmentSettings.get();
        for (int slot = 0; slot < entries.size(); slot++) {
            NamespacedKey key = entries.get(slot);
            int limit = settings.limits().getOrDefault(key, 0);
            inventory.setItem(slot, GuiItems.namedItem(Material.ENCHANTED_BOOK,
                Component.text(enchantmentName(key) + ": " + (limit == -1 ? "BANNED" : limit == 0 ? "UNRESTRICTED" : "MAX " + limit),
                    settingColor(limit)),
                List.of(Component.text(key.toString(), NamedTextColor.GRAY),
                    Component.text("Click to edit in chat."),
                    Component.text("-1 = banned, 0 = unrestricted, 1–255 = maximum level."))));
        }
        inventory.setItem(45, GuiItems.namedItem(Material.REDSTONE_TORCH,
            Component.text("Module: " + onOff(settings.enabled()), NamedTextColor.GOLD),
            List.of(Component.text("Applies to gear, including admins and creative."),
                Component.text("Enchanted books remain unrestricted."),
                Component.text("Removing restrictions does not restore changed items."), Component.text("Click to toggle."))));
        if (page > 0) inventory.setItem(48, GuiItems.namedItem(Material.ARROW,
            Component.text("Previous Page", NamedTextColor.YELLOW), List.of()));
        inventory.setItem(49, backItem());
        if (page + 1 < pages) inventory.setItem(50, GuiItems.namedItem(Material.ARROW,
            Component.text("Next Page", NamedTextColor.YELLOW), List.of()));
        admin.openInventory(inventory);
    }

    private static String enchantmentName(NamespacedKey key) {
        return java.util.Arrays.stream(key.getKey().replace('/', '_').split("_"))
            .filter(word -> !word.isEmpty())
            .map(word -> Character.toUpperCase(word.charAt(0)) + word.substring(1))
            .collect(java.util.stream.Collectors.joining(" "));
    }

    private void handleEnchantmentClick(Player admin, int slot, EnchantmentMenuHolder holder) {
        if (slot == 49) open(admin);
        else if (slot == 45) {
            enchantmentUpdater.accept(enchantmentSettings.get().withEnabled(!enchantmentSettings.get().enabled()));
            openEnchantments(admin, holder.page());
        } else if (slot == 48 && admin.getOpenInventory().getTopInventory().getItem(slot) != null)
            openEnchantments(admin, holder.page() - 1);
        else if (slot == 50 && admin.getOpenInventory().getTopInventory().getItem(slot) != null)
            openEnchantments(admin, holder.page() + 1);
        else {
            NamespacedKey key = holder.enchantmentAt(slot);
            if (key != null) beginEdit(admin,
                new PendingEdit(PendingInput.ENCHANTMENT, null, MenuSection.ENCHANTMENTS, key, holder.page()),
                "Set " + enchantmentName(key) + ": -1 to ban, 0 for unrestricted, 1–255 for maximum level, or cancel.");
        }
    }

    public void openCombatLog(Player admin) {
        if (!authorized(admin)) return;
        JudgmentSettings settings = settingsSupplier.get();
        CombatLogMenuHolder holder = new CombatLogMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, MODULE_SIZE,
            Component.text("CombatLog Settings", NamedTextColor.YELLOW));
        holder.setInventory(inventory);
        inventory.setItem(COMBAT_TAG_SLOT, GuiItems.namedItem(Material.CLOCK,
            Component.text("Combat Tag: " + DurationParser.formatMillis(settings.combatTagMillis()), NamedTextColor.YELLOW),
            List.of(Component.text("Click to edit in chat."))));
        inventory.setItem(PROMPT_TIMEOUT_SLOT, GuiItems.namedItem(Material.REPEATER,
            Component.text("Prompt Timeout: " + DurationParser.formatMillis(settings.promptTimeoutMillis()), NamedTextColor.GREEN),
            List.of(Component.text("Click to edit in chat."))));
        inventory.setItem(MODE_SLOT, GuiItems.namedItem(Material.IRON_SWORD,
            Component.text("Mode: " + settings.effectivePunishmentMode().displayName(), NamedTextColor.AQUA),
            List.of(Component.text("Instant is reserved for a future release."))));
        inventory.setItem(COMBAT_TIMER_BAR_SLOT, GuiItems.namedItem(Material.RED_DYE,
            Component.text("Combat Timer Boss Bar: " + onOff(settings.combatTimerBossBar()), NamedTextColor.RED),
            List.of(Component.text("Show remaining combat time above the hotbar."), Component.text("Click to toggle."))));
        inventory.setItem(INVISIBLE_KILLER_SLOT, GuiItems.namedItem(Material.ENDER_EYE,
            Component.text("Invisible Killer Masking: " + onOff(settings.invisibleKillerObfuscation()), NamedTextColor.LIGHT_PURPLE),
            List.of(Component.text("Hide invisible killers in public death messages."), Component.text("Click to toggle."))));
        addBack(inventory);
        admin.openInventory(inventory);
    }

    public void openPvpTags(Player admin) {
        if (!authorized(admin)) return;
        PvpSettings pvp = pvpSettings.get();
        PvpTagsMenuHolder holder = new PvpTagsMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, MODULE_SIZE,
            Component.text("PvP Tag Settings", NamedTextColor.RED));
        holder.setInventory(inventory);
        inventory.setItem(PVP_MODULE_SLOT, GuiItems.namedItem(Material.REDSTONE_TORCH,
            Component.text("PvP Tags Module: " + onOff(pvp.enabled()), NamedTextColor.GOLD),
            List.of(Component.text("When off, PvP is active for everyone without name tags."), Component.text("Click to toggle."))));
        inventory.setItem(PVP_DEFAULT_SLOT, GuiItems.namedItem(Material.LEVER,
            Component.text("Default PvP: " + onOff(pvp.defaultEnabled()), NamedTextColor.RED),
            List.of(Component.text("Applies to new preferences only."), Component.text("Click to toggle."))));
        inventory.setItem(PVP_COOLDOWN_SLOT, GuiItems.namedItem(Material.CLOCK,
            Component.text("PvP Toggle Cooldown: " + DurationParser.formatMillis(pvp.toggleCooldownMillis()), NamedTextColor.YELLOW),
            List.of(Component.text("Click to edit in chat."))));
        inventory.setItem(PVP_DELAY_SLOT, GuiItems.namedItem(Material.SHIELD,
            Component.text("PvP Post-Combat Wait: " + DurationParser.formatMillis(pvp.postCombatDelayMillis()), NamedTextColor.GREEN),
            List.of(Component.text("Starts when the last combat tag ends."), Component.text("Click to edit in chat."))));
        inventory.setItem(PVP_END_LOCK_SLOT, GuiItems.namedItem(Material.END_STONE,
            Component.text("End PvP Toggle Lock: " + onOff(pvp.preventToggleInEnd()), NamedTextColor.DARK_PURPLE),
            List.of(Component.text("Prevent PvP status changes in the End."), Component.text("Click to toggle."))));
        inventory.setItem(PVP_NETHER_LOCK_SLOT, GuiItems.namedItem(Material.NETHERRACK,
            Component.text("Nether PvP Toggle Lock: " + onOff(pvp.preventToggleInNether()), NamedTextColor.DARK_RED),
            List.of(Component.text("Prevent PvP status changes in the Nether."), Component.text("Click to toggle."))));
        inventory.setItem(PVP_DAMAGE_PROTECTION_SLOT, GuiItems.namedItem(Material.TOTEM_OF_UNDYING,
            Component.text("Untagged Player-Damage Protection: " + onOff(pvp.protectUntaggedFromPlayerDamage()), NamedTextColor.AQUA),
            List.of(Component.text("Block player-credited damage, including explosions, unless both players have PvP on."),
                Component.text("Click to toggle."))));
        addBack(inventory);
        admin.openInventory(inventory);
    }

    public void openCombatItems(Player admin) {
        if (!authorized(admin)) return;
        CombatItemMenuHolder holder = new CombatItemMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, COMBAT_RULES_SIZE,
            Component.text("Combat Rules", NamedTextColor.RED));
        holder.setInventory(inventory);
        inventory.setItem(COMBAT_RULE_BOSS_BAR_SLOT, GuiItems.namedItem(Material.EXPERIENCE_BOTTLE,
            Component.text("Cooldown Boss Bars: " + onOff(settingsSupplier.get().itemCooldownBossBars()), NamedTextColor.AQUA),
            List.of(Component.text("Show a decreasing bar for every active item cooldown."), Component.text("Click to toggle."))));
        inventory.setItem(5, GuiItems.namedItem(Material.FEATHER,
            Component.text("Require Landing After Banned Flight: " + onOff(combatItemSettings.get().requireLanding()), NamedTextColor.AQUA),
            List.of(Component.text("Elytra banned: land after gliding."),
                Component.text("Only rockets banned: land after boosting."),
                Component.text("Neither banned: no landing requirement."), Component.text("Click to toggle."))));
        inventory.setItem(9, GuiItems.namedItem(Material.WRITABLE_BOOK,
            Component.text("Managed Items & Abilities", NamedTextColor.AQUA), List.of(Component.text("Cooldown, ban, and scope controls."))));
        inventory.setItem(27, GuiItems.namedItem(Material.TNT,
            Component.text("Explosives", NamedTextColor.RED), List.of(Component.text("Cooldown, scope, and player-damage controls."))));
        for (int index = 0; index < MANAGED_ACTIONS.length; index++)
            inventory.setItem(MANAGED_SLOTS[index], combatRuleItem(MANAGED_ACTIONS[index]));
        inventory.setItem(COMBAT_RULE_PEARLS_SLOT, GuiItems.namedItem(Material.ENDER_PEARL,
            Component.text("Ender Pearls", NamedTextColor.AQUA),
            List.of(Component.text("Cooldown, ban, range, and Riptide or Lunge controls."), Component.text("Click to open."))));
        for (int index = 0; index < EXPLOSIVE_ACTIONS.length; index++)
            inventory.setItem(EXPLOSIVE_SLOTS[index], combatRuleItem(EXPLOSIVE_ACTIONS[index]));
        inventory.setItem(COMBAT_RULE_BACK_SLOT, backItem());
        admin.openInventory(inventory);
    }

    private void openPearls(Player admin) {
        if (!authorized(admin)) return;
        PearlMenuHolder holder = new PearlMenuHolder();
        Inventory inventory = Bukkit.createInventory(holder, MODULE_SIZE, Component.text("Ender Pearls", NamedTextColor.AQUA));
        holder.setInventory(inventory);
        inventory.setItem(PEARL_COOLDOWN_SLOT, combatRuleItem(CombatItemAction.ENDER_PEARLS));
        inventory.setItem(PEARL_MOBILITY_SLOT, combatRuleItem(CombatItemAction.PEARLS_AFTER_MOBILITY));
        CombatItemSettings rules = combatItemSettings.get();
        double blocks = rules.pearlRangeBlocks();
        String range = blocks == 0.0 ? "UNLIMITED" : formatNumber(blocks) + " blocks";
        inventory.setItem(PEARL_RANGE_SLOT, GuiItems.namedItem(Material.COMPASS,
            Component.text("Maximum Horizontal Distance: " + range, settingColor(blocks)),
            List.of(scopeLore(rules.pearlRangeScope(), true),
                Component.text("Measured from your position when the pearl lands."),
                Component.text("Left-click: edit distance."), Component.text("Right-click: toggle scope."))));
        inventory.setItem(BACK_SLOT, GuiItems.namedItem(Material.BARRIER, Component.text("Back", NamedTextColor.GRAY),
            List.of(Component.text("Return to Combat Rules."))));
        admin.openInventory(inventory);
    }

    private org.bukkit.inventory.ItemStack combatRuleItem(CombatItemAction action) {
        CombatItemSettings settings = combatItemSettings.get();
        double seconds = settings.seconds(action);
        boolean postMobility = action == CombatItemAction.PEARLS_AFTER_MOBILITY;
        java.util.ArrayList<Component> lore = new java.util.ArrayList<>();
        lore.add(scopeLore(settings.scope(action), action == CombatItemAction.ENDER_PEARLS || postMobility));
        if (action.explosive()) lore.add(Component.text("Player damage: " + formatNumber(settings.damageModifier(action)) + "x", NamedTextColor.RED));
        lore.add(Component.text(postMobility ? "0 = off, positive = cooldown seconds."
            : "-1 = banned, 0 = unrestricted, positive = cooldown seconds."));
        lore.add(Component.text("Left-click: edit cooldown."));
        lore.add(Component.text("Right-click: toggle scope."));
        if (action.explosive()) lore.add(Component.text("Shift-left-click: edit player damage."));
        String label = switch (action) {
            case ENDER_PEARLS -> "Pearl Cooldown / Ban";
            case PEARLS_AFTER_MOBILITY -> "Cooldown After Riptide or Lunge";
            default -> action.displayName();
        };
        String value = postMobility && seconds == 0.0 ? "OFF" : formatCombatItemSetting(seconds);
        return GuiItems.namedItem(combatRuleIcon(action), Component.text(label + ": " + value, settingColor(seconds)), lore);
    }

    private static Component scopeLore(CombatItemScope scope, boolean pearlRule) {
        String label = pearlRule && scope == CombatItemScope.PVP_ONLY ? "COMBAT ONLY" : scope.displayName();
        return Component.text("Scope: " + label, scope == CombatItemScope.GLOBAL ? NamedTextColor.GOLD : NamedTextColor.AQUA);
    }

    private static ItemStack combatRuleIcon(CombatItemAction action) {
        if (action == CombatItemAction.HARMING_ARROWS) {
            ItemStack arrow = new ItemStack(Material.TIPPED_ARROW);
            org.bukkit.inventory.meta.PotionMeta meta = (org.bukkit.inventory.meta.PotionMeta) arrow.getItemMeta();
            meta.setBasePotionType(org.bukkit.potion.PotionType.HARMING);
            arrow.setItemMeta(meta);
            return arrow;
        }
        if (action != CombatItemAction.FIREWORK_CROSSBOWS) return new ItemStack(action.icon());
        ItemStack crossbow = new ItemStack(Material.CROSSBOW);
        CrossbowMeta meta = (CrossbowMeta) crossbow.getItemMeta();
        meta.addChargedProjectile(new ItemStack(Material.FIREWORK_ROCKET));
        crossbow.setItemMeta(meta);
        return crossbow;
    }

    public void handleClick(Player admin, int rawSlot, ClickType clickType) {
        if (!admin.hasPermission("judgment.admin")) {
            admin.closeInventory();
            return;
        }
        InventoryHolder holder = admin.getOpenInventory().getTopInventory().getHolder();
        if (holder instanceof SettingsMenuHolder) handleMainClick(admin, rawSlot);
        else if (holder instanceof CombatLogMenuHolder) handleCombatLogClick(admin, rawSlot);
        else if (holder instanceof PvpTagsMenuHolder) handlePvpClick(admin, rawSlot);
        else if (holder instanceof CombatItemMenuHolder) handleCombatRuleClick(admin, rawSlot, clickType);
        else if (holder instanceof PearlMenuHolder) handlePearlClick(admin, rawSlot, clickType);
        else if (holder instanceof EnchantmentMenuHolder enchantments) handleEnchantmentClick(admin, rawSlot, enchantments);
    }

    private void handleMainClick(Player admin, int slot) {
        switch (slot) {
            case MAIN_COMBAT_LOG_SLOT -> openCombatLog(admin);
            case MAIN_PVP_TAGS_SLOT -> openPvpTags(admin);
            case MAIN_COMBAT_RULES_SLOT -> openCombatItems(admin);
            case MAIN_ENCHANTMENTS_SLOT -> openEnchantments(admin, 0);
            default -> { }
        }
    }

    private void handleCombatLogClick(Player admin, int slot) {
        if (slot == BACK_SLOT) open(admin);
        else if (slot == COMBAT_TIMER_BAR_SLOT) {
            combatTimerBossBarUpdater.accept(!settingsSupplier.get().combatTimerBossBar());
            openCombatLog(admin);
        } else if (slot == INVISIBLE_KILLER_SLOT) {
            invisibleKillerUpdater.accept(!settingsSupplier.get().invisibleKillerObfuscation());
            openCombatLog(admin);
        } else if (slot == COMBAT_TAG_SLOT) {
            beginEdit(admin, new PendingEdit(PendingInput.COMBAT_TAG_DURATION, null, MenuSection.COMBAT_LOG),
                "Type a duration like 0s, 30s, 5m, 1h, or cancel.");
        } else if (slot == PROMPT_TIMEOUT_SLOT) {
            beginEdit(admin, new PendingEdit(PendingInput.PROMPT_TIMEOUT_DURATION, null, MenuSection.COMBAT_LOG),
                "Type a duration like 1s, 10s, 5m, 1h, or cancel.");
        } else if (slot == MODE_SLOT) {
            admin.sendMessage(Component.text("Instant mode is reserved for a future release. Relog remains active.", NamedTextColor.YELLOW));
        }
    }

    private void handlePvpClick(Player admin, int slot) {
        PvpSettings old = pvpSettings.get();
        if (slot == BACK_SLOT) open(admin);
        else if (slot == PVP_MODULE_SLOT) {
            pvpUpdater.accept(new PvpSettings(!old.enabled(), old.defaultEnabled(), old.toggleCooldownMillis(), old.postCombatDelayMillis(),
                old.preventToggleInEnd(), old.preventToggleInNether(), old.protectUntaggedFromPlayerDamage()));
            openPvpTags(admin);
        }
        else if (slot == PVP_DEFAULT_SLOT) {
            pvpUpdater.accept(new PvpSettings(old.enabled(), !old.defaultEnabled(), old.toggleCooldownMillis(), old.postCombatDelayMillis(),
                old.preventToggleInEnd(), old.preventToggleInNether(), old.protectUntaggedFromPlayerDamage()));
            openPvpTags(admin);
        } else if (slot == PVP_END_LOCK_SLOT) {
            pvpUpdater.accept(new PvpSettings(old.enabled(), old.defaultEnabled(), old.toggleCooldownMillis(), old.postCombatDelayMillis(),
                !old.preventToggleInEnd(), old.preventToggleInNether(), old.protectUntaggedFromPlayerDamage()));
            openPvpTags(admin);
        } else if (slot == PVP_NETHER_LOCK_SLOT) {
            pvpUpdater.accept(new PvpSettings(old.enabled(), old.defaultEnabled(), old.toggleCooldownMillis(), old.postCombatDelayMillis(),
                old.preventToggleInEnd(), !old.preventToggleInNether(), old.protectUntaggedFromPlayerDamage()));
            openPvpTags(admin);
        } else if (slot == PVP_DAMAGE_PROTECTION_SLOT) {
            pvpUpdater.accept(new PvpSettings(old.enabled(), old.defaultEnabled(), old.toggleCooldownMillis(), old.postCombatDelayMillis(),
                old.preventToggleInEnd(), old.preventToggleInNether(), !old.protectUntaggedFromPlayerDamage()));
            openPvpTags(admin);
        } else if (slot == PVP_COOLDOWN_SLOT || slot == PVP_DELAY_SLOT) {
            PendingInput input = slot == PVP_COOLDOWN_SLOT ? PendingInput.PVP_COOLDOWN : PendingInput.PVP_DELAY;
            beginEdit(admin, new PendingEdit(input, null, MenuSection.PVP_TAGS),
                "Type a duration like 0s, 10m, 24h, or cancel.");
        }
    }

    private void handleCombatRuleClick(Player admin, int slot, ClickType clickType) {
        if (slot == 5) {
            requireLandingUpdater.accept(!combatItemSettings.get().requireLanding());
            openCombatItems(admin);
            return;
        }
        if (slot == COMBAT_RULE_BOSS_BAR_SLOT) {
            itemCooldownBossBarUpdater.accept(!settingsSupplier.get().itemCooldownBossBars());
            openCombatItems(admin);
            return;
        }
        if (slot == COMBAT_RULE_BACK_SLOT) {
            open(admin);
            return;
        }
        if (slot == COMBAT_RULE_PEARLS_SLOT) {
            openPearls(admin);
            return;
        }
        handleItemRuleClick(admin, combatItemActionAt(slot), clickType, MenuSection.COMBAT_RULES);
    }

    private void handlePearlClick(Player admin, int slot, ClickType clickType) {
        switch (slot) {
            case BACK_SLOT -> openCombatItems(admin);
            case PEARL_COOLDOWN_SLOT -> handleItemRuleClick(admin, CombatItemAction.ENDER_PEARLS, clickType, MenuSection.PEARLS);
            case PEARL_MOBILITY_SLOT -> handleItemRuleClick(admin, CombatItemAction.PEARLS_AFTER_MOBILITY, clickType, MenuSection.PEARLS);
            case PEARL_RANGE_SLOT -> {
                if (clickType.isRightClick()) {
                    CombatItemSettings rules = combatItemSettings.get();
                    pearlRangeUpdater.accept(rules.pearlRangeBlocks(), rules.pearlRangeScope().toggled());
                    openPearls(admin);
                } else if (clickType.isLeftClick()) {
                    beginEdit(admin, new PendingEdit(PendingInput.PEARL_RANGE, null, MenuSection.PEARLS), PEARL_RANGE_PROMPT);
                }
            }
            default -> { }
        }
    }

    private void handleItemRuleClick(Player admin, CombatItemAction action, ClickType clickType, MenuSection menu) {
        if (action == null) return;
        if (action.explosive() && clickType.isShiftClick() && clickType.isLeftClick()) {
            beginEdit(admin, new PendingEdit(PendingInput.EXPLOSIVE_DAMAGE, action, menu),
                "Enter a nonnegative player-damage multiplier such as 0, 0.5, or 1, or cancel.");
        } else if (clickType.isRightClick()) {
            combatItemScopeUpdater.accept(action, combatItemSettings.get().scope(action).toggled());
            reopen(admin, menu);
        } else if (clickType.isLeftClick()) {
            beginEdit(admin, new PendingEdit(PendingInput.COMBAT_ITEM, action, menu),
                action == CombatItemAction.PEARLS_AFTER_MOBILITY ? PEARL_MOBILITY_PROMPT
                    : "Enter -1 to ban, 0 for no cooldown, or positive cooldown seconds, or cancel.");
        }
    }

    private void beginEdit(Player admin, PendingEdit edit, String prompt) {
        pendingEdits.put(admin.getUniqueId(), edit);
        admin.closeInventory();
        admin.sendMessage(Component.text(prompt, NamedTextColor.YELLOW));
    }

    public boolean handleChat(Player admin, String message) {
        PendingEdit edit = pendingEdits.remove(admin.getUniqueId());
        if (edit == null) return false;
        Bukkit.getScheduler().runTask(plugin, () -> applyChatEdit(admin, message, edit));
        return true;
    }

    private void applyChatEdit(Player admin, String message, PendingEdit edit) {
        if (!admin.isOnline() || !admin.hasPermission("judgment.admin")) return;
        if (message.equalsIgnoreCase("cancel")) {
            admin.sendMessage(Component.text("Cancelled setting change.", NamedTextColor.YELLOW));
            reopen(admin, edit);
            return;
        }
        if (edit.input() == PendingInput.ENCHANTMENT) {
            Integer limit = parseEnchantmentLimit(message);
            if (limit == null || edit.enchantment() == null) {
                retry(admin, edit, "Enter -1, 0, or an integer from 1 through 255, or cancel.");
                return;
            }
            enchantmentUpdater.accept(enchantmentSettings.get().with(edit.enchantment(), limit));
            admin.sendMessage(Component.text("Updated " + enchantmentName(edit.enchantment()) + " enchantment rule.", NamedTextColor.GREEN));
            reopen(admin, edit);
            return;
        }
        if (edit.input() == PendingInput.COMBAT_ITEM) {
            boolean postMobility = edit.action() == CombatItemAction.PEARLS_AFTER_MOBILITY;
            Double seconds = postMobility ? parseNonnegativeNumber(message) : parseCombatItemSeconds(message);
            if (seconds == null || edit.action() == null) {
                retry(admin, edit, postMobility ? PEARL_MOBILITY_PROMPT : "Enter -1, 0, or a positive number of seconds, or cancel.");
                return;
            }
            combatItemUpdater.accept(edit.action(), seconds);
            admin.sendMessage(Component.text("Updated " + edit.action().displayName() + " combat rule.", NamedTextColor.GREEN));
            reopen(admin, edit.returnMenu());
            return;
        }
        if (edit.input() == PendingInput.PEARL_RANGE) {
            Double blocks = parseNonnegativeNumber(message);
            if (blocks == null) {
                retry(admin, edit, PEARL_RANGE_PROMPT);
                return;
            }
            pearlRangeUpdater.accept(blocks, combatItemSettings.get().pearlRangeScope());
            admin.sendMessage(Component.text("Updated maximum pearl distance.", NamedTextColor.GREEN));
            reopen(admin, edit.returnMenu());
            return;
        }
        if (edit.input() == PendingInput.EXPLOSIVE_DAMAGE) {
            Double modifier = parseDamageModifier(message);
            if (modifier == null || edit.action() == null) {
                retry(admin, edit, "Enter a finite nonnegative multiplier such as 0, 0.5, or 1, or cancel.");
                return;
            }
            damageModifierUpdater.accept(edit.action(), modifier);
            admin.sendMessage(Component.text("Updated " + edit.action().displayName() + " player damage.", NamedTextColor.GREEN));
            reopen(admin, edit.returnMenu());
            return;
        }
        Long millis = DurationParser.parseMillis(message);
        if (millis == null) {
            retry(admin, edit, "Use a duration like 0s, 30s, 5m, 1h, or cancel.");
            return;
        }
        switch (edit.input()) {
            case PVP_COOLDOWN, PVP_DELAY -> {
                PvpSettings old = pvpSettings.get();
                pvpUpdater.accept(new PvpSettings(old.enabled(), old.defaultEnabled(),
                    edit.input() == PendingInput.PVP_COOLDOWN ? millis : old.toggleCooldownMillis(),
                    edit.input() == PendingInput.PVP_DELAY ? millis : old.postCombatDelayMillis(),
                    old.preventToggleInEnd(), old.preventToggleInNether()));
                admin.sendMessage(Component.text("Updated PvP settings.", NamedTextColor.GREEN));
            }
            case COMBAT_TAG_DURATION -> {
                combatTagUpdater.accept(millis);
                admin.sendMessage(Component.text("Updated combat tag duration.", NamedTextColor.GREEN));
            }
            case PROMPT_TIMEOUT_DURATION -> {
                promptTimeoutUpdater.accept(millis);
                admin.sendMessage(Component.text("Updated prompt timeout.", NamedTextColor.GREEN));
            }
            default -> { }
        }
        reopen(admin, edit.returnMenu());
    }

    private void retry(Player admin, PendingEdit edit, String message) {
        admin.sendMessage(Component.text(message, NamedTextColor.RED));
        pendingEdits.put(admin.getUniqueId(), edit);
    }

    private void reopen(Player admin, MenuSection section) {
        switch (section) {
            case COMBAT_LOG -> openCombatLog(admin);
            case PVP_TAGS -> openPvpTags(admin);
            case COMBAT_RULES -> openCombatItems(admin);
            case PEARLS -> openPearls(admin);
            case ENCHANTMENTS -> openEnchantments(admin, 0);
        }
    }

    private void reopen(Player admin, PendingEdit edit) {
        if (edit.returnMenu() == MenuSection.ENCHANTMENTS) openEnchantments(admin, edit.page());
        else reopen(admin, edit.returnMenu());
    }

    public static boolean isSettingsHolder(InventoryHolder holder) {
        return holder instanceof SettingsMenuHolder || holder instanceof CombatLogMenuHolder
            || holder instanceof PvpTagsMenuHolder || holder instanceof CombatItemMenuHolder
            || holder instanceof PearlMenuHolder || holder instanceof EnchantmentMenuHolder;
    }

    private boolean authorized(Player admin) {
        if (admin.hasPermission("judgment.admin")) return true;
        admin.sendMessage(Component.text("You do not have permission to manage Judgment.", NamedTextColor.RED));
        return false;
    }

    private static void addBack(Inventory inventory) { inventory.setItem(BACK_SLOT, backItem()); }

    private static org.bukkit.inventory.ItemStack backItem() {
        return GuiItems.namedItem(Material.BARRIER, Component.text("Back", NamedTextColor.GRAY),
            List.of(Component.text("Return to Judgment settings.")));
    }

    private static CombatItemAction combatItemActionAt(int slot) {
        for (int index = 0; index < MANAGED_SLOTS.length; index++)
            if (MANAGED_SLOTS[index] == slot) return MANAGED_ACTIONS[index];
        for (int index = 0; index < EXPLOSIVE_SLOTS.length; index++)
            if (EXPLOSIVE_SLOTS[index] == slot) return EXPLOSIVE_ACTIONS[index];
        return null;
    }

    static Double parseCombatItemSeconds(String raw) {
        try {
            double value = Double.parseDouble(raw.trim());
            return CombatItemSettings.valid(value) ? value : null;
        } catch (NullPointerException | NumberFormatException exception) {
            return null;
        }
    }

    static Double parseDamageModifier(String raw) {
        return parseNonnegativeNumber(raw);
    }

    private static Double parseNonnegativeNumber(String raw) {
        try {
            double value = Double.parseDouble(raw.trim());
            return CombatItemSettings.validNonnegative(value) ? value : null;
        } catch (NullPointerException | NumberFormatException exception) {
            return null;
        }
    }

    static Integer parseEnchantmentLimit(String raw) {
        try {
            int limit = Integer.parseInt(raw.trim());
            return EnchantmentSettings.valid(limit) ? limit : null;
        } catch (NullPointerException | NumberFormatException exception) {
            return null;
        }
    }

    private static String formatCombatItemSetting(double seconds) {
        if (seconds == -1.0) return "BANNED";
        if (seconds == 0.0) return "NO COOLDOWN";
        return formatNumber(seconds) + "s";
    }

    private static String formatNumber(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    private static NamedTextColor settingColor(double seconds) {
        return seconds == -1.0 ? NamedTextColor.RED : seconds == 0.0 ? NamedTextColor.GREEN : NamedTextColor.YELLOW;
    }

    private static String onOff(boolean value) { return value ? "ON" : "OFF"; }

    private enum PendingInput {
        COMBAT_TAG_DURATION, PROMPT_TIMEOUT_DURATION, PVP_COOLDOWN, PVP_DELAY, COMBAT_ITEM, PEARL_RANGE, EXPLOSIVE_DAMAGE, ENCHANTMENT
    }

    private enum MenuSection { COMBAT_LOG, PVP_TAGS, COMBAT_RULES, PEARLS, ENCHANTMENTS }

    private record PendingEdit(PendingInput input, CombatItemAction action, MenuSection returnMenu,
                               NamespacedKey enchantment, int page) {
        private PendingEdit(PendingInput input, CombatItemAction action, MenuSection returnMenu) {
            this(input, action, returnMenu, null, 0);
        }
    }
}
