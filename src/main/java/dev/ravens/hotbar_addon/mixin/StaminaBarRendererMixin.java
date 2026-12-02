package dev.ravens.hotbar_addon.mixin;

import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.client.BaseModBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "dev.muon.dynamic_resource_bars.render.StaminaBarRenderer", remap = false)
public abstract class StaminaBarRendererMixin {

    @Unique
    private static Player ravens$currentPlayer;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void ravens$onRenderHead(GuiGraphics graphics, Player player, float partialTicks, CallbackInfo ci) {
        if (AddonConfig.isAnimatedOrbsEnabled()) {
            ravens$currentPlayer = null;
            ci.cancel();
            return;
        }
        ravens$currentPlayer = player;
        if (!BaseModBridge.isEditModeEnabled()
                && !BaseModBridge.isShowingMountHealth(player)
                && !BaseModBridge.hasActiveStaminaProvider(player)) {
            ravens$currentPlayer = null;
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private static void ravens$onRenderReturn(GuiGraphics graphics, Player player, float partialTicks, CallbackInfo ci) {
        ravens$currentPlayer = null;
    }

    @Inject(method = "shouldBarFade", at = @At("HEAD"), cancellable = true)
    private static void ravens$onShouldBarFade(Player player, @Coerce Object values, CallbackInfoReturnable<Boolean> cir) {
        Player active = player != null ? player : ravens$currentPlayer;
        if (BaseModBridge.isShowingMountHealth(active) || BaseModBridge.hasActiveStaminaProvider(active)) {
            cir.setReturnValue(false);
        }
    }
}
