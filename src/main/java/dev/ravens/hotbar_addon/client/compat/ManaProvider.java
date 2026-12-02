package dev.ravens.hotbar_addon.client.compat;

import net.minecraft.world.entity.player.Player;

public interface ManaProvider {

    String modId();

    double getCurrentMana(Player player);

    float getMaxMana(Player player);

    default float getReservedMana() {
        return 0.0f;
    }

    default boolean hasSpecificVisibilityLogic() {
        return false;
    }

    default boolean shouldDisplayBarOverride(Player player) {
        return true;
    }

    default boolean forceShowBarConditions(Player player) {
        return false;
    }
}
