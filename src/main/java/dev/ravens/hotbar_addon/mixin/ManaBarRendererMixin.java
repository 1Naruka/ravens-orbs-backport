package dev.ravens.hotbar_addon.mixin;

import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.client.BaseModBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Pseudo
@Mixin(targets = "dev.muon.dynamic_resource_bars.render.ManaBarRenderer", remap = false)
public abstract class ManaBarRendererMixin {

    @Unique
    private static Object ravens$currentManaProvider;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private static void ravens$onRenderHead(GuiGraphics graphics, float partialTicks,
                                            @Coerce Object manaProvider, Player player, CallbackInfo ci) {
        if (AddonConfig.isAnimatedOrbsEnabled()) {
            ravens$currentManaProvider = null;
            ci.cancel();
            return;
        }
        ravens$currentManaProvider = manaProvider;
        if (!BaseModBridge.isEditModeEnabled() && !BaseModBridge.hasActiveManaProvider(manaProvider)) {
            ravens$currentManaProvider = null;
            ci.cancel();
        }
    }

    @Inject(method = "render", at = @At("RETURN"))
    private static void ravens$onRenderReturn(GuiGraphics graphics, float partialTicks,
                                              @Coerce Object manaProvider, Player player, CallbackInfo ci) {
        ravens$currentManaProvider = null;
    }

    @Redirect(
            method = "render",
            at = @At(
                    value = "FIELD",
                    target = "Ldev/muon/dynamic_resource_bars/config/ClientConfig;fadeManaWhenFull:Z",
                    opcode = Opcodes.GETFIELD
            )
    )
    private static boolean ravens$redirectFadeManaWhenFull(@Coerce Object config) {
        if (AddonConfig.alwaysShowManaOrb() && BaseModBridge.hasActiveManaProvider(ravens$currentManaProvider)) {
            return false;
        }
        return BaseModBridge.getFadeManaWhenFull(config);
    }
}
