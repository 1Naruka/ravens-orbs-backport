package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

public final class RpgManaBridge implements ManaProvider {

    public static final String MOD_ID = "rpgmana";

    private static boolean initialized;
    private static Class<?> manaInterfaceClass;
    private static Method getManaMethod;
    private static Method getMaxManaMethod;
    private static Class<?> spellCasterClass;
    private static Method isCastingMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            manaInterfaceClass = Class.forName("com.cleannrooster.rpgmana.api.ManaInterface");
            getManaMethod = manaInterfaceClass.getMethod("getMana");
            getMaxManaMethod = manaInterfaceClass.getMethod("getMaxMana");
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
        if (player == null || manaInterfaceClass == null || !manaInterfaceClass.isInstance(player)) return 0.0;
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
        if (player == null || manaInterfaceClass == null || !manaInterfaceClass.isInstance(player)) return 0.0f;
        try {
            Object val = getMaxManaMethod.invoke(player);
            return val instanceof Number n ? n.floatValue() : 0.0f;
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
