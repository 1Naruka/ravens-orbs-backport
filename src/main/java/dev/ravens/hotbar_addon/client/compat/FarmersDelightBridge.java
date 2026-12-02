package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

public final class FarmersDelightBridge {

    public static final String MOD_ID = "farmersdelight";
    private static final ResourceLocation COMFORT_ID = new ResourceLocation(MOD_ID, "comfort");
    private static final ResourceLocation NOURISHMENT_ID = new ResourceLocation(MOD_ID, "nourishment");

    private FarmersDelightBridge() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    public static boolean hasComfort(Player player) {
        if (player == null || !isLoaded()) return false;
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(COMFORT_ID);
        return effect != null && player.hasEffect(effect);
    }

    public static boolean hasNourishment(Player player) {
        if (player == null || !isLoaded()) return false;
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(NOURISHMENT_ID);
        return effect != null && player.hasEffect(effect);
    }
}
