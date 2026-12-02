package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

public final class ManaAttributesBridge implements ManaProvider {

    public static final String MOD_ID = "manaattributes";

    private static boolean initialized;
    private static Class<?> manaEntityClass;
    private static Method getManaMethod;
    private static Method getMaxManaMethod;
    private static Method getReservedManaMethod;
    private static Class<?> spellCasterClass;
    private static Method isCastingMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            manaEntityClass = Class.forName("com.github.theredbrain.manaattributes.entity.ManaUsingEntity");
            getManaMethod = manaEntityClass.getMethod("manaattributes$getMana");
            getMaxManaMethod = manaEntityClass.getMethod("manaattributes$getMaxMana");
            getReservedManaMethod = manaEntityClass.getMethod("manaattributes$getReservedMana");
        } catch (Throwable ignored) {}
        try {
            spellCasterClass = Class.forName("net.spell_engine.internals.casting.SpellCasterClient");
            isCastingMethod = spellCasterClass.getMethod("isCastingSpell");
        } catch (Throwable ignored) {}
    }

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public double getCurrentMana(Player player) {
        ensureInit();
        if (player == null || manaEntityClass == null || !manaEntityClass.isInstance(player)) return 0.0;
        try {
            Object val = getManaMethod.invoke(player);
            return val instanceof Number n ? n.doubleValue() : 0.0;
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    @Override
    public float getMaxMana(Player player) {
        ensureInit();
        if (player == null || manaEntityClass == null || !manaEntityClass.isInstance(player)) return 0.0f;
        try {
            Object val = getMaxManaMethod.invoke(player);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public float getReservedMana() {
        ensureInit();
        Player player = Minecraft.getInstance().player;
        if (player == null || manaEntityClass == null || !manaEntityClass.isInstance(player) || getReservedManaMethod == null) {
            return 0.0f;
        }
        try {
            Object val = getReservedManaMethod.invoke(player);
            return val instanceof Number n ? n.floatValue() / 100.0f : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public boolean forceShowBarConditions(Player player) {
        ensureInit();
        if (player == null || spellCasterClass == null || !spellCasterClass.isInstance(player)) return false;
        try {
            return Boolean.TRUE.equals(isCastingMethod.invoke(player));
        } catch (Throwable ignored) {
            return false;
        }
    }
}
