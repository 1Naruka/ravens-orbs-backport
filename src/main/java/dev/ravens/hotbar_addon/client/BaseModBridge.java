package dev.ravens.hotbar_addon.client;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class BaseModBridge {

    private static boolean initialized;
    private static boolean available;

    private static Method getClientConfig;
    private static Method isEditModeEnabled;

    private static Field manaBarBehaviorField;
    private static Field fadeManaWhenFullField;
    private static Method manaIsModLoaded;
    private static Method manaGetMaxMana;

    private static Field staminaBarBehaviorField;
    private static Field mergeMountHealthField;
    private static Field enableMountHealthField;
    private static Field armorBarBehaviorField;
    private static Field airBarBehaviorField;
    private static Method staminaIsModLoaded;
    private static Method staminaGetCurrentProvider;
    private static Method staminaGetMaxStamina;

    private BaseModBridge() {}

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> configMgr = Class.forName("dev.muon.dynamic_resource_bars.config.ModConfigManager");
            Class<?> clientCfg = Class.forName("dev.muon.dynamic_resource_bars.config.ClientConfig");
            getClientConfig = configMgr.getMethod("getClient");

            isEditModeEnabled = findMethod("dev.muon.dynamic_resource_bars.util.EditModeManager", "isEditModeEnabled");

            manaBarBehaviorField = findField(clientCfg, "manaBarBehavior");
            fadeManaWhenFullField = findField(clientCfg, "fadeManaWhenFull");
            staminaBarBehaviorField = findField(clientCfg, "staminaBarBehavior");
            mergeMountHealthField = findField(clientCfg, "mergeMountHealth");
            enableMountHealthField = findField(clientCfg, "enableMountHealth");
            armorBarBehaviorField = findField(clientCfg, "armorBarBehavior");
            airBarBehaviorField = findField(clientCfg, "airBarBehavior");

            Class<?> manaBehavior = findClass("dev.muon.dynamic_resource_bars.provider.ManaBarBehavior");
            Class<?> manaProvider = findClass("dev.muon.dynamic_resource_bars.provider.ManaProvider");
            Class<?> manaMgr = findClass("dev.muon.dynamic_resource_bars.compat.ManaProviderManager");
            if (manaMgr != null && manaBehavior != null) {
                manaIsModLoaded = findMethod(manaMgr, "isModLoaded", manaBehavior);
            }
            if (manaProvider != null) {
                manaGetMaxMana = findMethod(manaProvider, "getMaxMana");
            }

            Class<?> staminaBehavior = findClass("dev.muon.dynamic_resource_bars.provider.StaminaBarBehavior");
            Class<?> staminaProvider = findClass("dev.muon.dynamic_resource_bars.provider.StaminaProvider");
            Class<?> staminaMgr = findClass("dev.muon.dynamic_resource_bars.compat.StaminaProviderManager");
            if (staminaMgr != null && staminaBehavior != null) {
                staminaIsModLoaded = findMethod(staminaMgr, "isModLoaded", staminaBehavior);
                staminaGetCurrentProvider = findMethod(staminaMgr, "getCurrentProvider");
            }
            if (staminaProvider != null) {
                staminaGetMaxStamina = findMethod(staminaProvider, "getMaxStamina", Player.class);
            }

            available = true;
        } catch (Throwable ignored) {
            available = false;
        }
    }

    private static Class<?> findClass(String name) {
        try {
            return Class.forName(name);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Field findField(Class<?> cls, String name) {
        try {
            return cls.getField(name);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static Method findMethod(String className, String methodName, Class<?>... params) {
        Class<?> cls = findClass(className);
        return cls == null ? null : findMethod(cls, methodName, params);
    }

    private static Method findMethod(Class<?> cls, String methodName, Class<?>... params) {
        try {
            return cls.getMethod(methodName, params);
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isEditModeEnabled() {
        ensureInit();
        if (!available || isEditModeEnabled == null) return false;
        try {
            return Boolean.TRUE.equals(isEditModeEnabled.invoke(null));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static String getManaBehaviorName() {
        return readEnumName(manaBarBehaviorField);
    }

    public static String getStaminaBehaviorName() {
        return readEnumName(staminaBarBehaviorField);
    }

    public static String getArmorBehaviorName() {
        return readEnumName(armorBarBehaviorField);
    }

    public static String getAirBehaviorName() {
        return readEnumName(airBarBehaviorField);
    }

    private static String readEnumName(Field field) {
        ensureInit();
        if (!available || field == null) return null;
        try {
            Object cfg = getClientConfig.invoke(null);
            if (cfg == null) return null;
            Object behavior = field.get(cfg);
            return behavior instanceof Enum<?> e ? e.name() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean shouldMergeMountHealth() {
        ensureInit();
        if (!available || mergeMountHealthField == null) return true;
        try {
            Object cfg = getClientConfig.invoke(null);
            if (cfg == null) return true;
            boolean merge = mergeMountHealthField.getBoolean(cfg);
            boolean enableMount = enableMountHealthField == null || enableMountHealthField.getBoolean(cfg);
            return merge && enableMount;
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean hasActiveManaProvider(Object manaProvider) {
        ensureInit();
        if (!available || manaProvider == null || manaBarBehaviorField == null || manaIsModLoaded == null || manaGetMaxMana == null) {
            return false;
        }
        try {
            Object cfg = getClientConfig.invoke(null);
            if (cfg == null) return false;
            Object behavior = manaBarBehaviorField.get(cfg);
            if (behavior == null || "OFF".equals(((Enum<?>) behavior).name())) return false;
            if (!Boolean.TRUE.equals(manaIsModLoaded.invoke(null, behavior))) return false;
            float maxMana = ((Number) manaGetMaxMana.invoke(manaProvider)).floatValue();
            return maxMana > 0.0F;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean hasActiveStaminaProvider(Player player) {
        ensureInit();
        if (!available || player == null || staminaBarBehaviorField == null || staminaIsModLoaded == null
                || staminaGetCurrentProvider == null || staminaGetMaxStamina == null) {
            return false;
        }
        try {
            Object cfg = getClientConfig.invoke(null);
            if (cfg == null) return false;
            Object behavior = staminaBarBehaviorField.get(cfg);
            if (behavior == null || "OFF".equals(((Enum<?>) behavior).name())) return false;
            if (!Boolean.TRUE.equals(staminaIsModLoaded.invoke(null, behavior))) return false;
            Object provider = staminaGetCurrentProvider.invoke(null);
            if (provider == null) return false;
            float maxStamina = ((Number) staminaGetMaxStamina.invoke(provider, player)).floatValue();
            return maxStamina > 0.0F;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean isShowingMountHealth(Player player) {
        if (player == null) return false;
        return shouldMergeMountHealth() && player.getVehicle() instanceof LivingEntity;
    }

    public static boolean getFadeManaWhenFull(Object config) {
        ensureInit();
        if (!available || config == null || fadeManaWhenFullField == null) return true;
        try {
            return fadeManaWhenFullField.getBoolean(config);
        } catch (Throwable ignored) {
            return true;
        }
    }
}
