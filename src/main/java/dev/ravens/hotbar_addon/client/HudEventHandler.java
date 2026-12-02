package dev.ravens.hotbar_addon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.compat.ArsNouveauBridge;
import dev.ravens.hotbar_addon.client.compat.IronsSpellbooksBridge;
import dev.ravens.hotbar_addon.client.compat.ParaglidersBridge;
import dev.ravens.hotbar_addon.client.compat.ResourceProviderResolver;
import dev.ravens.hotbar_addon.client.compat.RpgManaBridge;
import dev.ravens.hotbar_addon.client.compat.StaminaProvider;
import dev.ravens.hotbar_addon.client.orb.AirOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.ArmorOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.HealthOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.ManaOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.StaminaOrbRenderer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class HudEventHandler {

    private static final ResourceLocation BASE_RESOURCE_BARS = new ResourceLocation("dynamic_resource_bars", "resource_bars");
    private static final ResourceLocation IRONS_MANA_OVERLAY = new ResourceLocation("irons_spellbooks", "mana_overlay");
    private static final ResourceLocation ARS_MANA_HUD = new ResourceLocation("ars_nouveau", "mana_hud");
    private static final ResourceLocation RPGMANA_HUD = new ResourceLocation("rpgmana", "mana_hud");
    private static final ResourceLocation PARAGLIDER_STAMINA_WHEEL = new ResourceLocation("paraglider", "stamina_wheel");
    private static final ResourceLocation PARAGLIDER_STAMINA_HUD = new ResourceLocation("paraglider", "stamina_hud");
    private static final ResourceLocation FD_COMFORT = new ResourceLocation("farmersdelight", "comfort");
    private static final ResourceLocation FD_NOURISHMENT = new ResourceLocation("farmersdelight", "nourishment");

    private static final ResourceLocation ORB_HEALTH_ID = RavensHotbarAddon.loc("orb_health");

    private static final float OFFHAND_Z_BEHIND = -260.0F;
    private static final float XP_Z_BEHIND = -50.0F;
    private static final float XP_Z_FRONT = 100.0F;
    private static final float ORB_TEXT_Z = 250.0F;
    private static final float OFFHAND_Z_FRONT = 300.0F;

    private static boolean hotbarReplaced;

    private HudEventHandler() {}

    public static void onRegisterOverlays(RegisterGuiOverlaysEvent event) {
        event.registerAbove(VanillaGuiOverlay.HOTBAR.id(), "custom_hotbar", (gui, graphics, partialTick, width, height) -> {
            if (!hotbarReplaced) return;
            gui.setupOverlayRenderState(true, false);
            CustomHudRenderer.renderHotbar(graphics, partialTick);
        });

        event.registerBelow(VanillaGuiOverlay.PLAYER_HEALTH.id(), "custom_offhand_behind", (gui, graphics, partialTick, width, height) -> {
            if (!hotbarReplaced || AddonConfig.isOffhandOnTop()) return;
            gui.setupOverlayRenderState(true, false);
            CustomHudRenderer.renderOffhand(graphics, partialTick, OFFHAND_Z_BEHIND);
        });

        event.registerBelow(VanillaGuiOverlay.PLAYER_HEALTH.id(), "custom_info_bar_behind", (gui, graphics, partialTick, width, height) -> {
            if (AddonConfig.isXpBarOnTop() || !CustomHudRenderer.shouldReplaceInfoBar()) return;
            renderCustomInfoBar(gui, graphics, XP_Z_BEHIND);
        });

        event.registerAbove(VanillaGuiOverlay.PLAYER_HEALTH.id(), "orb_health", (gui, graphics, partialTick, width, height) -> {
            if (!shouldRenderOrbs(gui)) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            gui.setupOverlayRenderState(true, false);
            HealthOrbRenderer.INSTANCE.render(graphics, player, partialTick);
            gui.leftHeight = Math.max(gui.leftHeight, 46);
        });

        event.registerAbove(ORB_HEALTH_ID, "orb_mana", (gui, graphics, partialTick, width, height) -> {
            if (!shouldRenderOrbs(gui)) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            gui.setupOverlayRenderState(true, false);
            ManaOrbRenderer.INSTANCE.render(graphics, player, partialTick);
        });

        event.registerAbove(VanillaGuiOverlay.FOOD_LEVEL.id(), "orb_stamina", (gui, graphics, partialTick, width, height) -> {
            if (!shouldRenderOrbs(gui)) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            gui.setupOverlayRenderState(true, false);
            StaminaOrbRenderer.INSTANCE.render(graphics, player, partialTick);
            gui.rightHeight = Math.max(gui.rightHeight, 46);
        });

        event.registerAbove(VanillaGuiOverlay.ARMOR_LEVEL.id(), "orb_armor", (gui, graphics, partialTick, width, height) -> {
            if (!shouldRenderOrbs(gui)) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            gui.setupOverlayRenderState(true, false);
            ArmorOrbRenderer.INSTANCE.render(graphics, player, partialTick);
        });

        event.registerAbove(VanillaGuiOverlay.AIR_LEVEL.id(), "orb_air", (gui, graphics, partialTick, width, height) -> {
            if (!shouldRenderOrbs(gui)) return;
            Player player = Minecraft.getInstance().player;
            if (player == null) return;
            gui.setupOverlayRenderState(true, false);
            AirOrbRenderer.INSTANCE.render(graphics, player, partialTick);
        });

        event.registerAbove(VanillaGuiOverlay.EXPERIENCE_BAR.id(), "custom_info_bar", (gui, graphics, partialTick, width, height) -> {
            if (!AddonConfig.isXpBarOnTop() || !CustomHudRenderer.shouldReplaceInfoBar()) return;
            renderCustomInfoBar(gui, graphics, XP_Z_FRONT);
        });

        event.registerBelow(VanillaGuiOverlay.ITEM_NAME.id(), "custom_offhand", (gui, graphics, partialTick, width, height) -> {
            if (shouldRenderOrbs(gui)) {
                Player player = Minecraft.getInstance().player;
                if (player != null) {
                    gui.setupOverlayRenderState(true, false);
                    graphics.pose().pushPose();
                    try {
                        graphics.pose().translate(0.0F, 0.0F, ORB_TEXT_Z);
                        HealthOrbRenderer.INSTANCE.renderTextOverlay(graphics, player);
                        ManaOrbRenderer.INSTANCE.renderTextOverlay(graphics, player);
                        StaminaOrbRenderer.INSTANCE.renderTextOverlay(graphics, player);
                        ArmorOrbRenderer.INSTANCE.renderTextOverlay(graphics, player);
                        AirOrbRenderer.INSTANCE.renderTextOverlay(graphics, player);
                        graphics.flush();
                    } finally {
                        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                        RenderSystem.disableBlend();
                        graphics.pose().popPose();
                    }
                }
            }
            if (hotbarReplaced && AddonConfig.isOffhandOnTop()) {
                gui.setupOverlayRenderState(true, false);
                CustomHudRenderer.renderOffhand(graphics, partialTick, OFFHAND_Z_FRONT);
            }
        });
    }

    private static void renderCustomInfoBar(ForgeGui gui, GuiGraphics graphics, float zOffset) {
        gui.setupOverlayRenderState(true, false);
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, zOffset);
            CustomHudRenderer.renderInfoBar(graphics);
            if (CustomHudRenderer.shouldReplaceExperienceLevel()) {
                CustomHudRenderer.renderExperienceLevel(graphics);
            }
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
        gui.leftHeight = Math.max(gui.leftHeight, 46);
        gui.rightHeight = Math.max(gui.rightHeight, 46);
    }

    private static boolean shouldRenderOrbs(ForgeGui gui) {
        if (!AddonConfig.isAnimatedOrbsEnabled()) return false;
        Minecraft mc = gui.getMinecraft();
        if (mc.options.hideGui || mc.player == null) return false;
        return gui.shouldDrawSurvivalElements();
    }

    @SubscribeEvent
    public static void onRenderGuiPre(RenderGuiEvent.Pre event) {
        hotbarReplaced = false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onRenderOverlayPre(RenderGuiOverlayEvent.Pre event) {
        var overlay = event.getOverlay();
        ResourceLocation id = overlay.id();

        if (overlay == VanillaGuiOverlay.HOTBAR.type() && CustomHudRenderer.shouldReplaceHotbar()) {
            event.setCanceled(true);
            hotbarReplaced = true;
            return;
        }
        if ((overlay == VanillaGuiOverlay.JUMP_BAR.type() || overlay == VanillaGuiOverlay.EXPERIENCE_BAR.type())
                && CustomHudRenderer.shouldReplaceInfoBar()) {
            event.setCanceled(true);
            return;
        }

        if (!AddonConfig.isAnimatedOrbsEnabled()) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null) return;
        Player player = mc.player;

        if (BASE_RESOURCE_BARS.equals(id)) {
            event.setCanceled(true);
            return;
        }

        if (IRONS_MANA_OVERLAY.equals(id) && ResourceProviderResolver.isManaModActive(IronsSpellbooksBridge.MOD_ID, player)) {
            event.setCanceled(true);
            return;
        }
        if (ARS_MANA_HUD.equals(id) && ResourceProviderResolver.isManaModActive(ArsNouveauBridge.MOD_ID, player)) {
            event.setCanceled(true);
            return;
        }
        if (RPGMANA_HUD.equals(id) && ResourceProviderResolver.isManaModActive(RpgManaBridge.MOD_ID, player)) {
            event.setCanceled(true);
            return;
        }

        if ((PARAGLIDER_STAMINA_WHEEL.equals(id) || PARAGLIDER_STAMINA_HUD.equals(id))
                && ResourceProviderResolver.isStaminaModActive(ParaglidersBridge.MOD_ID, player)) {
            event.setCanceled(true);
            return;
        }

        if (overlay == VanillaGuiOverlay.PLAYER_HEALTH.type()) {
            event.setCanceled(true);
            return;
        }
        if (overlay == VanillaGuiOverlay.FOOD_LEVEL.type()) {
            StaminaProvider stamina = ResourceProviderResolver.resolveActiveStaminaProvider(player);
            if (stamina != null && stamina.isFoodMode()) {
                event.setCanceled(true);
            }
            return;
        }
        if (overlay == VanillaGuiOverlay.MOUNT_HEALTH.type() && BaseModBridge.shouldMergeMountHealth()) {
            event.setCanceled(true);
            return;
        }
        if (overlay == VanillaGuiOverlay.ARMOR_LEVEL.type() && ArmorOrbRenderer.shouldSuppressVanillaArmor()) {
            event.setCanceled(true);
            return;
        }
        if (overlay == VanillaGuiOverlay.AIR_LEVEL.type() && AirOrbRenderer.shouldSuppressVanillaAir()) {
            event.setCanceled(true);
            return;
        }

        if (FD_COMFORT.equals(id)) {
            event.setCanceled(true);
            return;
        }
        if (FD_NOURISHMENT.equals(id)) {
            StaminaProvider stamina = ResourceProviderResolver.resolveActiveStaminaProvider(player);
            if (stamina != null && stamina.isFoodMode()) {
                event.setCanceled(true);
            }
        }
    }
}
