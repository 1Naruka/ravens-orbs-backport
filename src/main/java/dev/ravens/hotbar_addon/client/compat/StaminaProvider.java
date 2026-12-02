package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;

public interface StaminaProvider {

    String modId();

    float getCurrentStamina(Player player);

    float getMaxStamina(Player player);

    default float getExtraStamina(Player player) {
        return 0.0f;
    }

    default String getBarTexture(Player player, float currentValue) {
        return "stamina_bar";
    }

    default boolean isFoodMode() {
        return false;
    }
}
