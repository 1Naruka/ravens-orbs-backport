package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public final class FoodStaminaProvider implements StaminaProvider {

    public static final FoodStaminaProvider INSTANCE = new FoodStaminaProvider();

    private FoodStaminaProvider() {}

    @Override
    public String modId() {
        return "minecraft";
    }

    @Override
    public float getCurrentStamina(Player player) {
        return player == null ? 0.0f : player.getFoodData().getFoodLevel();
    }

    @Override
    public float getMaxStamina(Player player) {
        return 20.0f;
    }

    @Override
    public String getBarTexture(Player player, float currentValue) {
        if (player != null) {
            if (FarmersDelightBridge.hasNourishment(player)) {
                return "stamina_bar_nourished";
            }
            if (player.hasEffect(MobEffects.HUNGER)) {
                return "stamina_bar_hunger";
            }
        }
        if (currentValue <= 6.0f) {
            return "stamina_bar_critical";
        }
        return "stamina_bar";
    }

    @Override
    public boolean isFoodMode() {
        return true;
    }
}
