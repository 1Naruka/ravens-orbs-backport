package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Method;

public final class ParaglidersBridge implements StaminaProvider {

    public static final String MOD_ID = "paraglider";

    private static boolean initialized;
    private static Method lookupMethod;
    private static Method currentMethod;
    private static Method maxMethod;
    private static Method extraMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;

        try {
            Class<?> staminaCls = Class.forName("tictim.paraglider.api.stamina.Stamina");
            Method get = staminaCls.getMethod("get", Player.class);
            Method cur = staminaCls.getMethod("stamina");
            Method max = staminaCls.getMethod("maxStamina");
            Method extra = null;
            try {
                extra = staminaCls.getMethod("extraStamina");
            } catch (Throwable ignored) {}
            lookupMethod = get;
            currentMethod = cur;
            maxMethod = max;
            extraMethod = extra;
            return;
        } catch (Throwable ignored) {}

        try {
            Class<?> movCls = Class.forName("tictim.paraglider.api.movement.Movement");
            Method get = movCls.getMethod("get", Player.class);
            Method cur = findMethod(movCls, "stamina", "getStamina");
            Method max = findMethod(movCls, "maxStamina", "getMaxStamina");
            if (cur != null && max != null) {
                lookupMethod = get;
                currentMethod = cur;
                maxMethod = max;
                return;
            }
        } catch (Throwable ignored) {}

        try {
            Class<?> pmCls = Class.forName("tictim.paraglider.capabilities.PlayerMovement");
            Method of = pmCls.getMethod("of", Player.class);
            Method cur = findMethod(pmCls, "getStamina", "stamina");
            Method max = findMethod(pmCls, "getMaxStamina", "maxStamina");
            if (cur != null && max != null) {
                lookupMethod = of;
                currentMethod = cur;
                maxMethod = max;
            }
        } catch (Throwable ignored) {}
    }

    private static Method findMethod(Class<?> cls, String... names) {
        for (String name : names) {
            try {
                return cls.getMethod(name);
            } catch (Throwable ignored) {}
        }
        return null;
    }

    private static Object resolveHolder(Player player) {
        ensureInit();
        if (player == null || lookupMethod == null) return null;
        try {
            return lookupMethod.invoke(null, player);
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public float getCurrentStamina(Player player) {
        Object holder = resolveHolder(player);
        if (holder == null || currentMethod == null) return 0.0f;
        try {
            Object val = currentMethod.invoke(holder);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public float getMaxStamina(Player player) {
        Object holder = resolveHolder(player);
        if (holder == null || maxMethod == null) return 0.0f;
        try {
            Object val = maxMethod.invoke(holder);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public float getExtraStamina(Player player) {
        Object holder = resolveHolder(player);
        if (holder == null || extraMethod == null) return 0.0f;
        try {
            Object val = extraMethod.invoke(holder);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public String getBarTexture(Player player, float currentValue) {
        float max = getMaxStamina(player);
        if (max > 0.0f && (currentValue / max) <= 0.25f) {
            return "stamina_bar_critical";
        }
        return "stamina_bar";
    }
}
