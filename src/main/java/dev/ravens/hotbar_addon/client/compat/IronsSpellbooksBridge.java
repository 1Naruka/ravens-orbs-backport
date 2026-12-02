package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class IronsSpellbooksBridge implements ManaProvider {

    public static final String MOD_ID = "irons_spellbooks";
    private static final ResourceLocation MAX_MANA_ATTR_ID = new ResourceLocation(MOD_ID, "max_mana");

    private static boolean initialized;
    private static Method getPlayerManaMethod;
    private static Method shouldShowManaBarMethod;
    private static Object maxManaRegistryObj;
    private static Method registryObjGetMethod;

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> clientMagicData = Class.forName("io.redspace.ironsspellbooks.player.ClientMagicData");
            getPlayerManaMethod = clientMagicData.getMethod("getPlayerMana");
        } catch (Throwable ignored) {}
        try {
            Class<?> manaOverlay = Class.forName("io.redspace.ironsspellbooks.gui.overlays.ManaBarOverlay");
            shouldShowManaBarMethod = manaOverlay.getMethod("shouldShowManaBar", Player.class);
        } catch (Throwable ignored) {}
        try {
            Class<?> attrReg = Class.forName("io.redspace.ironsspellbooks.api.registry.AttributeRegistry");
            Field f = attrReg.getField("MAX_MANA");
            maxManaRegistryObj = f.get(null);
            if (maxManaRegistryObj != null) {
                registryObjGetMethod = maxManaRegistryObj.getClass().getMethod("get");
            }
        } catch (Throwable ignored) {}
    }

    @Override
    public String modId() {
        return MOD_ID;
    }

    @Override
    public double getCurrentMana(Player player) {
        ensureInit();
        if (getPlayerManaMethod == null) return 0.0;
        try {
            Object val = getPlayerManaMethod.invoke(null);
            return val instanceof Number n ? n.doubleValue() : 0.0;
        } catch (Throwable ignored) {
            return 0.0;
        }
    }

    @Override
    public float getMaxMana(Player player) {
        if (player == null) return 0.0f;
        Attribute attr = ForgeRegistries.ATTRIBUTES.getValue(MAX_MANA_ATTR_ID);
        if (attr == null) {
            ensureInit();
            if (maxManaRegistryObj != null && registryObjGetMethod != null) {
                try {
                    Object resolved = registryObjGetMethod.invoke(maxManaRegistryObj);
                    if (resolved instanceof Attribute a) {
                        attr = a;
                    }
                } catch (Throwable ignored) {}
            }
        }
        if (attr != null) {
            AttributeInstance inst = player.getAttribute(attr);
            if (inst != null) {
                return (float) inst.getValue();
            }
        }
        return 0.0f;
    }

    @Override
    public boolean hasSpecificVisibilityLogic() {
        return true;
    }

    @Override
    public boolean shouldDisplayBarOverride(Player player) {
        ensureInit();
        if (player == null || shouldShowManaBarMethod == null) return true;
        try {
            return Boolean.TRUE.equals(shouldShowManaBarMethod.invoke(null, player));
        } catch (Throwable ignored) {
            return true;
        }
    }
}
