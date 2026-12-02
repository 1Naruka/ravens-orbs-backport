package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

public final class StaminaAttributesBridge implements StaminaProvider {

    public static final String MOD_ID = "staminaattributes";

    private static boolean initialized;
    private static Class<?> staminaEntityClass;
    private static Method getStaminaMethod;
    private static Method getMaxStaminaMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            staminaEntityClass = Class.forName("com.github.theredbrain.staminaattributes.entity.StaminaUsingEntity");
            getStaminaMethod = staminaEntityClass.getMethod("staminaattributes$getStamina");
            getMaxStaminaMethod = staminaEntityClass.getMethod("staminaattributes$getMaxStamina");
        } catch (Throwable ignored) {}
    }

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public float getCurrentStamina(Player player) {
        ensureInit();
        if (player == null || staminaEntityClass == null || !staminaEntityClass.isInstance(player)) return 0.0f;
        try {
            Object val = getStaminaMethod.invoke(player);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public float getMaxStamina(Player player) {
        ensureInit();
        if (player == null || staminaEntityClass == null || !staminaEntityClass.isInstance(player)) return 0.0f;
        try {
            Object val = getMaxStaminaMethod.invoke(player);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }
}
