package dev.ravens.hotbar_addon;

import net.minecraftforge.common.ForgeConfigSpec;

public final class AddonConfig {

    public static final int OFFSET_LIMIT = 2000;

    public static final ForgeConfigSpec SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CUSTOM_HOTBAR;
    public static final ForgeConfigSpec.BooleanValue ENABLE_CUSTOM_XP_BAR;
    public static final ForgeConfigSpec.BooleanValue XP_BAR_ON_TOP;
    public static final ForgeConfigSpec.BooleanValue OFFHAND_ON_TOP;
    public static final ForgeConfigSpec.BooleanValue ENABLE_ANIMATED_ORBS;
    public static final ForgeConfigSpec.BooleanValue ALWAYS_SHOW_AIR_ORB;
    public static final ForgeConfigSpec.BooleanValue ALWAYS_SHOW_MANA_ORB;

    public static final ForgeConfigSpec.IntValue HEALTH_OFFSET_X;
    public static final ForgeConfigSpec.IntValue HEALTH_OFFSET_Y;
    public static final ForgeConfigSpec.IntValue STAMINA_OFFSET_X;
    public static final ForgeConfigSpec.IntValue STAMINA_OFFSET_Y;
    public static final ForgeConfigSpec.IntValue MANA_OFFSET_X;
    public static final ForgeConfigSpec.IntValue MANA_OFFSET_Y;
    public static final ForgeConfigSpec.IntValue ARMOR_OFFSET_X;
    public static final ForgeConfigSpec.IntValue ARMOR_OFFSET_Y;
    public static final ForgeConfigSpec.IntValue AIR_OFFSET_X;
    public static final ForgeConfigSpec.IntValue AIR_OFFSET_Y;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("hud");
        ENABLE_CUSTOM_HOTBAR = builder
                .comment("Enable custom hotbar and offhand slot. Disable to restore vanilla hotbar.")
                .define("enableCustomHotbar", true);
        ENABLE_CUSTOM_XP_BAR = builder
                .comment("Enable custom XP/jump bar and level badge. Disable to keep Minecraft's vanilla XP bar.")
                .define("enableCustomXpBar", true);
        XP_BAR_ON_TOP = builder
                .comment("Render custom XP bar and level badge above orbs (true) or behind them (false).")
                .define("xpBarOnTop", true);
        OFFHAND_ON_TOP = builder
                .comment("Render custom offhand slot above orbs (true) or behind them (false).")
                .define("offhandOnTop", true);
        ENABLE_ANIMATED_ORBS = builder
                .comment("Enable animated resource orbs (Health, Stamina, Mana, Armor, Air) and suppress the base mod's old bars.")
                .define("enableAnimatedOrbs", true);
        ALWAYS_SHOW_AIR_ORB = builder
                .comment("Keep the air orb always visible at full opacity even out of water and at full air.")
                .define("alwaysShowAirOrb", false);
        ALWAYS_SHOW_MANA_ORB = builder
                .comment("Keep the mana orb always visible when a compatible mana mod is installed and active.")
                .define("alwaysShowManaOrb", true);
        builder.pop();

        builder.push("positions");
        HEALTH_OFFSET_X = builder.defineInRange("healthOffsetX", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        HEALTH_OFFSET_Y = builder.defineInRange("healthOffsetY", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        STAMINA_OFFSET_X = builder.defineInRange("staminaOffsetX", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        STAMINA_OFFSET_Y = builder.defineInRange("staminaOffsetY", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        MANA_OFFSET_X = builder.defineInRange("manaOffsetX", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        MANA_OFFSET_Y = builder.defineInRange("manaOffsetY", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        ARMOR_OFFSET_X = builder.defineInRange("armorOffsetX", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        ARMOR_OFFSET_Y = builder.defineInRange("armorOffsetY", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        AIR_OFFSET_X = builder.defineInRange("airOffsetX", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        AIR_OFFSET_Y = builder.defineInRange("airOffsetY", 0, -OFFSET_LIMIT, OFFSET_LIMIT);
        builder.pop();

        SPEC = builder.build();
    }

    private AddonConfig() {}

    public static boolean isCustomHotbarEnabled() {
        return !SPEC.isLoaded() || ENABLE_CUSTOM_HOTBAR.get();
    }

    public static boolean isCustomXpBarEnabled() {
        return !SPEC.isLoaded() || ENABLE_CUSTOM_XP_BAR.get();
    }

    public static boolean isXpBarOnTop() {
        return !SPEC.isLoaded() || XP_BAR_ON_TOP.get();
    }

    public static boolean isOffhandOnTop() {
        return !SPEC.isLoaded() || OFFHAND_ON_TOP.get();
    }

    public static boolean isAnimatedOrbsEnabled() {
        return !SPEC.isLoaded() || ENABLE_ANIMATED_ORBS.get();
    }

    public static boolean alwaysShowAirOrb() {
        return SPEC.isLoaded() && ALWAYS_SHOW_AIR_ORB.get();
    }

    public static boolean alwaysShowManaOrb() {
        return !SPEC.isLoaded() || ALWAYS_SHOW_MANA_ORB.get();
    }

    public static void setCustomHotbarEnabled(boolean value) {
        ENABLE_CUSTOM_HOTBAR.set(value);
        save();
    }

    public static void setCustomXpBarEnabled(boolean value) {
        ENABLE_CUSTOM_XP_BAR.set(value);
        save();
    }

    public static void setXpBarOnTop(boolean value) {
        XP_BAR_ON_TOP.set(value);
        save();
    }

    public static void setOffhandOnTop(boolean value) {
        OFFHAND_ON_TOP.set(value);
        save();
    }

    public static void setAnimatedOrbsEnabled(boolean value) {
        ENABLE_ANIMATED_ORBS.set(value);
        save();
    }

    public static void setAlwaysShowAirOrb(boolean value) {
        ALWAYS_SHOW_AIR_ORB.set(value);
        save();
    }

    public static void setAlwaysShowManaOrb(boolean value) {
        ALWAYS_SHOW_MANA_ORB.set(value);
        save();
    }

    public static int getOrbOffsetX(OrbType type) {
        if (!SPEC.isLoaded()) return 0;
        return switch (type) {
            case HEALTH -> HEALTH_OFFSET_X.get();
            case STAMINA -> STAMINA_OFFSET_X.get();
            case MANA -> MANA_OFFSET_X.get();
            case ARMOR -> ARMOR_OFFSET_X.get();
            case AIR -> AIR_OFFSET_X.get();
        };
    }

    public static int getOrbOffsetY(OrbType type) {
        if (!SPEC.isLoaded()) return 0;
        return switch (type) {
            case HEALTH -> HEALTH_OFFSET_Y.get();
            case STAMINA -> STAMINA_OFFSET_Y.get();
            case MANA -> MANA_OFFSET_Y.get();
            case ARMOR -> ARMOR_OFFSET_Y.get();
            case AIR -> AIR_OFFSET_Y.get();
        };
    }

    public static void setOrbOffset(OrbType type, int x, int y) {
        int clampedX = Math.max(-OFFSET_LIMIT, Math.min(OFFSET_LIMIT, x));
        int clampedY = Math.max(-OFFSET_LIMIT, Math.min(OFFSET_LIMIT, y));
        switch (type) {
            case HEALTH -> {
                HEALTH_OFFSET_X.set(clampedX);
                HEALTH_OFFSET_Y.set(clampedY);
            }
            case STAMINA -> {
                STAMINA_OFFSET_X.set(clampedX);
                STAMINA_OFFSET_Y.set(clampedY);
            }
            case MANA -> {
                MANA_OFFSET_X.set(clampedX);
                MANA_OFFSET_Y.set(clampedY);
            }
            case ARMOR -> {
                ARMOR_OFFSET_X.set(clampedX);
                ARMOR_OFFSET_Y.set(clampedY);
            }
            case AIR -> {
                AIR_OFFSET_X.set(clampedX);
                AIR_OFFSET_Y.set(clampedY);
            }
        }
    }

    public static void resetOrbPositions() {
        for (OrbType type : OrbType.values()) {
            setOrbOffset(type, 0, 0);
        }
    }

    public static void resetDefaults() {
        ENABLE_CUSTOM_HOTBAR.set(true);
        ENABLE_CUSTOM_XP_BAR.set(true);
        XP_BAR_ON_TOP.set(true);
        OFFHAND_ON_TOP.set(true);
        ENABLE_ANIMATED_ORBS.set(true);
        ALWAYS_SHOW_AIR_ORB.set(false);
        ALWAYS_SHOW_MANA_ORB.set(true);
        resetOrbPositions();
        save();
    }

    public static void save() {
        if (SPEC.isLoaded()) {
            SPEC.save();
        }
    }
}
