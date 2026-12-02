package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.util.LazyOptional;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class ArsNouveauBridge implements ManaProvider {

    public static final String MOD_ID = "ars_nouveau";

    private static boolean initialized;
    private static Method getManaMethod;
    private static Method capGetCurrentMana;
    private static Method capGetMaxMana;
    private static Field reservedOverlayManaField;
    private static Method shouldDisplayBarMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> capReg = Class.forName("com.hollingsworth.arsnouveau.setup.registry.CapabilityRegistry");
            getManaMethod = capReg.getMethod("getMana", LivingEntity.class);
            Class<?> manaCap = Class.forName("com.hollingsworth.arsnouveau.api.mana.IManaCap");
            capGetCurrentMana = manaCap.getMethod("getCurrentMana");
            capGetMaxMana = manaCap.getMethod("getMaxMana");
        } catch (Throwable ignored) {}
        try {
            Class<?> clientInfo = Class.forName("com.hollingsworth.arsnouveau.client.ClientInfo");
            reservedOverlayManaField = clientInfo.getField("reservedOverlayMana");
        } catch (Throwable ignored) {}
        try {
            Class<?> guiManaHud = Class.forName("com.hollingsworth.arsnouveau.client.gui.GuiManaHUD");
            shouldDisplayBarMethod = guiManaHud.getMethod("shouldDisplayBar");
        } catch (Throwable ignored) {}
    }

    private static Object resolveCap(Player player) {
        ensureInit();
        if (player == null || getManaMethod == null) return null;
        try {
            Object raw = getManaMethod.invoke(null, player);
            if (raw instanceof LazyOptional<?> opt) {
                return opt.resolve().orElse(null);
            }
            return raw;
        } catch (Throwable ignored) {
            return null;
        }
    }

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public double getCurrentMana(Player player) {
        Object cap = resolveCap(player);
        if (cap == null || capGetCurrentMana == null) return 0.0;
        try {
            Object val = capGetCurrentMana.invoke(cap);
            return val instanceof Number n ? n.doubleValue() : 0.0;
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    @Override
    public float getMaxMana(Player player) {
        Object cap = resolveCap(player);
        if (cap == null || capGetMaxMana == null) return 0.0f;
        try {
            Object val = capGetMaxMana.invoke(cap);
            return val instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public float getReservedMana() {
        ensureInit();
        if (reservedOverlayManaField == null) return 0.0f;
        try {
            return reservedOverlayManaField.getFloat(null);
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }

    @Override
    public boolean hasSpecificVisibilityLogic() {
        return true;
    }

    @Override
    public boolean shouldDisplayBarOverride(Player player) {
        ensureInit();
        if (player == null || shouldDisplayBarMethod == null) return true;
        try {
            return Boolean.TRUE.equals(shouldDisplayBarMethod.invoke(null));
        } catch (Throwable ignored) {
            return true;
        }
    }
}
