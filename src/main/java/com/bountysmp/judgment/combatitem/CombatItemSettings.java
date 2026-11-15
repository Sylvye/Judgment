package com.bountysmp.judgment.combatitem;

import org.bukkit.configuration.file.FileConfiguration;

import java.util.EnumMap;
import java.util.Map;
import java.util.logging.Logger;

public final class CombatItemSettings {
    public static final String CONFIG_ROOT = "combat-item-cooldowns";
    public static final String SCOPE_CONFIG_ROOT = "combat-item-scopes";
    public static final String DAMAGE_MODIFIER_CONFIG_ROOT = "combat-item-damage-modifiers";
    public static final String REQUIRE_LANDING_CONFIG = "combat-item-require-landing";
    public static final String PEARL_RANGE_BLOCKS_CONFIG = "ender-pearl-range.max-horizontal-blocks";
    public static final String PEARL_RANGE_SCOPE_CONFIG = "ender-pearl-range.scope";
    private final Map<CombatItemAction, CombatItemRule> rules;
    private final boolean requireLanding;
    private final double pearlRangeBlocks;
    private final CombatItemScope pearlRangeScope;

    public CombatItemSettings(Map<CombatItemAction, Double> seconds) {
        this(seconds, Map.of());
    }

    public CombatItemSettings(Map<CombatItemAction, Double> seconds,
                              Map<CombatItemAction, CombatItemScope> scopes) {
        this(seconds, scopes, Map.of());
    }

    public CombatItemSettings(Map<CombatItemAction, Double> seconds,
                              Map<CombatItemAction, CombatItemScope> scopes,
                              Map<CombatItemAction, Double> damageModifiers) {
        this(seconds, scopes, damageModifiers, false);
    }

    public CombatItemSettings(Map<CombatItemAction, Double> seconds,
                              Map<CombatItemAction, CombatItemScope> scopes,
                              Map<CombatItemAction, Double> damageModifiers, boolean requireLanding) {
        this(toRules(seconds, scopes, damageModifiers), requireLanding, 0.0, CombatItemScope.PVP_ONLY);
    }

    private CombatItemSettings(Map<CombatItemAction, CombatItemRule> rules, boolean requireLanding,
                               double pearlRangeBlocks, CombatItemScope pearlRangeScope) {
        this.rules = Map.copyOf(rules);
        this.requireLanding = requireLanding;
        this.pearlRangeBlocks = pearlRangeBlocks;
        this.pearlRangeScope = pearlRangeScope;
    }

    private static Map<CombatItemAction, CombatItemRule> toRules(Map<CombatItemAction, Double> seconds,
            Map<CombatItemAction, CombatItemScope> scopes, Map<CombatItemAction, Double> damageModifiers) {
        EnumMap<CombatItemAction, CombatItemRule> copy = new EnumMap<>(CombatItemAction.class);
        for (CombatItemAction action : CombatItemAction.values())
            copy.put(action, new CombatItemRule(seconds.getOrDefault(action, 0.0),
                scopes.getOrDefault(action, CombatItemScope.PVP_ONLY),
                damageModifiers.getOrDefault(action, 1.0)));
        return copy;
    }

    public static CombatItemSettings defaults() { return new CombatItemSettings(Map.of()); }

    public static CombatItemSettings fromConfig(FileConfiguration config, Logger logger) {
        EnumMap<CombatItemAction, Double> values = new EnumMap<>(CombatItemAction.class);
        EnumMap<CombatItemAction, CombatItemScope> scopes = new EnumMap<>(CombatItemAction.class);
        EnumMap<CombatItemAction, Double> damageModifiers = new EnumMap<>(CombatItemAction.class);
        for (CombatItemAction action : CombatItemAction.values()) {
            String path = CONFIG_ROOT + "." + action.configKey();
            Object raw = config.get(path);
            double value = raw instanceof Number number ? number.doubleValue() : 0.0;
            if (raw != null && (!(raw instanceof Number) || !validCooldown(action, value))) {
                logger.warning("Invalid " + path + "; using 0 seconds.");
                value = 0.0;
            }
            values.put(action, value);
            String scopePath = SCOPE_CONFIG_ROOT + "." + action.configKey();
            scopes.put(action, readScope(config, logger, scopePath));
            double damageModifier = 1.0;
            if (action.explosive()) {
                String modifierPath = DAMAGE_MODIFIER_CONFIG_ROOT + "." + action.configKey();
                Object rawModifier = config.get(modifierPath);
                damageModifier = rawModifier instanceof Number number ? number.doubleValue() : 1.0;
                if (rawModifier != null && (!(rawModifier instanceof Number) || !validDamageModifier(damageModifier))) {
                    logger.warning("Invalid " + modifierPath + "; using 1.0.");
                    damageModifier = 1.0;
                }
            }
            damageModifiers.put(action, damageModifier);
        }
        Object rawRange = config.get(PEARL_RANGE_BLOCKS_CONFIG);
        double range = rawRange instanceof Number number ? number.doubleValue() : 0.0;
        if (rawRange != null && (!(rawRange instanceof Number) || !validNonnegative(range))) {
            logger.warning("Invalid " + PEARL_RANGE_BLOCKS_CONFIG + "; using unlimited range.");
            range = 0.0;
        }
        return new CombatItemSettings(toRules(values, scopes, damageModifiers),
            config.getBoolean(REQUIRE_LANDING_CONFIG, false), range, readScope(config, logger, PEARL_RANGE_SCOPE_CONFIG));
    }

    private static CombatItemScope readScope(FileConfiguration config, Logger logger, String path) {
        CombatItemScope scope = CombatItemScope.parse(config.getString(path));
        if (scope != null) return scope;
        logger.warning("Invalid " + path + "; using pvp.");
        return CombatItemScope.PVP_ONLY;
    }

    public boolean requireLanding() { return requireLanding; }

    public CombatItemSettings withRequireLanding(boolean enabled) {
        return new CombatItemSettings(rules, enabled, pearlRangeBlocks, pearlRangeScope);
    }

    public double pearlRangeBlocks() { return pearlRangeBlocks; }
    public CombatItemScope pearlRangeScope() { return pearlRangeScope; }

    public CombatItemSettings withPearlRange(double blocks, CombatItemScope scope) {
        if (!validNonnegative(blocks)) throw new IllegalArgumentException("Pearl range must be finite and nonnegative");
        return new CombatItemSettings(rules, requireLanding, blocks, scope);
    }

    public CombatItemRule rule(CombatItemAction action) { return rules.get(action); }
    public double seconds(CombatItemAction action) { return rule(action).seconds(); }
    public CombatItemScope scope(CombatItemAction action) { return rule(action).scope(); }
    public double damageModifier(CombatItemAction action) { return rule(action).damageModifier(); }

    public CombatItemSettings with(CombatItemAction action, double value) {
        if (!validCooldown(action, value)) throw new IllegalArgumentException("Invalid cooldown for " + action.displayName());
        return withRule(action, new CombatItemRule(value, scope(action), damageModifier(action)));
    }

    public CombatItemSettings withScope(CombatItemAction action, CombatItemScope scope) {
        return withRule(action, new CombatItemRule(seconds(action), scope, damageModifier(action)));
    }

    public CombatItemSettings withDamageModifier(CombatItemAction action, double modifier) {
        if (!action.explosive()) throw new IllegalArgumentException("Damage modifiers require an explosive action");
        if (!validDamageModifier(modifier)) throw new IllegalArgumentException("Damage modifier must be finite and nonnegative");
        return withRule(action, new CombatItemRule(seconds(action), scope(action), modifier));
    }

    private CombatItemSettings withRule(CombatItemAction changed, CombatItemRule rule) {
        EnumMap<CombatItemAction, CombatItemRule> copy = new EnumMap<>(rules);
        copy.put(changed, rule);
        return new CombatItemSettings(copy, requireLanding, pearlRangeBlocks, pearlRangeScope);
    }

    private static boolean validCooldown(CombatItemAction action, double value) {
        return action == CombatItemAction.PEARLS_AFTER_MOBILITY ? validNonnegative(value) : valid(value);
    }

    public static boolean valid(double value) {
        return Double.isFinite(value) && (value == -1.0 || value >= 0.0);
    }

    public static boolean validDamageModifier(double value) {
        return validNonnegative(value);
    }

    public static boolean validNonnegative(double value) {
        return Double.isFinite(value) && value >= 0.0;
    }
}
