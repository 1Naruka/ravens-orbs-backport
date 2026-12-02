package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

public final class AppleSkinBridge {

    public static final String MOD_ID = "appleskin";

    private static boolean initialized;
    private static Method canConsumeMethod;
    private static Method getModifiedFoodValuesMethod;
    private static Method getEstimatedHealthIncrementMethod;
    private static Field hungerField;

    private AppleSkinBridge() {}

    public static boolean isLoaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    private static void ensureInit() {
        if (initialized) return;
        initialized = true;
        try {
            Class<?> foodHelper = Class.forName("squeek.appleskin.helpers.FoodHelper");
            Class<?> foodValues = Class.forName("squeek.appleskin.api.food.FoodValues");
            canConsumeMethod = foodHelper.getMethod("canConsume", ItemStack.class, Player.class);
            getModifiedFoodValuesMethod = foodHelper.getMethod("getModifiedFoodValues", ItemStack.class, Player.class);
            getEstimatedHealthIncrementMethod = foodHelper.getMethod("getEstimatedHealthIncrement", ItemStack.class, foodValues, Player.class);
            hungerField = foodValues.getField("hunger");
        } catch (Throwable ignored) {}
    }

    public static ItemStack pickHeldFood(Player player) {
        if (player == null || !isLoaded()) return ItemStack.EMPTY;
        ItemStack main = player.getMainHandItem();
        if (!main.isEmpty() && canConsume(main, player)) return main;
        ItemStack off = player.getOffhandItem();
        if (!off.isEmpty() && canConsume(off, player)) return off;
        return ItemStack.EMPTY;
    }

    public static boolean canConsume(ItemStack stack, Player player) {
        if (!isLoaded() || stack.isEmpty() || player == null) return false;
        ensureInit();
        if (canConsumeMethod == null) return false;
        try {
            return Boolean.TRUE.equals(canConsumeMethod.invoke(null, stack, player));
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static int getFoodNutrition(Player player, ItemStack stack) {
        if (!canConsume(stack, player)) return 0;
        ensureInit();
        if (getModifiedFoodValuesMethod == null || hungerField == null) return 0;
        try {
            Object vals = getModifiedFoodValuesMethod.invoke(null, stack, player);
            if (vals == null) return 0;
            return hungerField.getInt(vals);
        } catch (Throwable ignored) {
            return 0;
        }
    }

    public static float getEstimatedHealthRestoration(Player player, ItemStack stack) {
        if (!canConsume(stack, player)) return 0.0f;
        ensureInit();
        if (getModifiedFoodValuesMethod == null || getEstimatedHealthIncrementMethod == null) return 0.0f;
        try {
            Object vals = getModifiedFoodValuesMethod.invoke(null, stack, player);
            if (vals == null) return 0.0f;
            Object res = getEstimatedHealthIncrementMethod.invoke(null, stack, vals, player);
            return res instanceof Number n ? n.floatValue() : 0.0f;
        } catch (Throwable ignored) {
            return 0.0f;
        }
    }
}
