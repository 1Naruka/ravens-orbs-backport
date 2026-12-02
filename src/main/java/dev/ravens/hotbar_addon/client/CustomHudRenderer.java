package dev.ravens.hotbar_addon.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

public final class CustomHudRenderer {

    private static final ResourceLocation HUD_HOTBAR = loc("textures/gui/hud_hotbar.png");
    private static final ResourceLocation HUD_OFFHAND_LEFT = loc("textures/gui/hud_offhand_left.png");
    private static final ResourceLocation HUD_OFFHAND_RIGHT = loc("textures/gui/hud_offhand_right.png");
    private static final ResourceLocation HUD_XP_BACKGROUND = loc("textures/gui/hud_xp_background.png");
    private static final ResourceLocation HUD_XP_BAR = loc("textures/gui/hud_xp_bar.png");
    private static final ResourceLocation HUD_JUMP_BAR = loc("textures/gui/hud_jump_bar.png");
    private static final ResourceLocation HUD_JUMP_BAR_COOLDOWN = loc("textures/gui/hud_jump_bar_cooldown.png");
    private static final ResourceLocation HUD_LEVEL_BADGE = loc("textures/gui/hud_level_badge.png");

    private static final ResourceLocation WIDGETS_LOCATION = new ResourceLocation("textures/gui/widgets.png");
    private static final ResourceLocation GUI_ICONS_LOCATION = new ResourceLocation("textures/gui/icons.png");

    private static final int HOTBAR_TEX_WIDTH = 194;
    private static final int HOTBAR_TEX_HEIGHT = 26;
    private static final int OFFHAND_TEX_WIDTH = 27;
    private static final int OFFHAND_TEX_HEIGHT = 26;
    private static final int XP_BG_WIDTH = 182;
    private static final int XP_BG_HEIGHT = 16;
    private static final int XP_FILL_WIDTH = 156;
    private static final int XP_FILL_HEIGHT = 3;
    private static final int LEVEL_BADGE_WIDTH = 36;
    private static final int LEVEL_BADGE_HEIGHT = 14;

    private CustomHudRenderer() {}

    private static ResourceLocation loc(String path) {
        return new ResourceLocation(RavensHotbarAddon.MOD_ID, path);
    }

    public static boolean shouldReplaceHotbar() {
        if (!AddonConfig.isCustomHotbarEnabled()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.gameMode == null) return false;
        if (mc.gameMode.getPlayerMode() == GameType.SPECTATOR) return false;
        return mc.getCameraEntity() instanceof Player;
    }

    public static boolean shouldReplaceInfoBar() {
        if (!AddonConfig.isCustomXpBarEnabled()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.gameMode == null) return false;
        return mc.player.jumpableVehicle() != null || mc.gameMode.hasExperience();
    }

    public static boolean shouldReplaceExperienceLevel() {
        if (!AddonConfig.isCustomXpBarEnabled()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.player == null || mc.gameMode == null) return false;
        return mc.player.jumpableVehicle() == null && mc.gameMode.hasExperience() && mc.player.experienceLevel > 0;
    }

    public static void renderHotbar(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player)) return;

        HumanoidArm offhandArm = player.getMainArm().getOpposite();
        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();

        graphics.pose().pushPose();
        try {
            // Keep hotbar frame at vanilla Z=-90 so base mod orbs sit cleanly over the outer trim.
            graphics.pose().translate(0.0F, 0.0F, -90.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            graphics.blit(HUD_HOTBAR,
                    screenCenter - 97, guiHeight - 25, 0, 0,
                    HOTBAR_TEX_WIDTH, HOTBAR_TEX_HEIGHT, HOTBAR_TEX_WIDTH, HOTBAR_TEX_HEIGHT);

            graphics.blit(WIDGETS_LOCATION,
                    screenCenter - 91 - 1 + player.getInventory().selected * 20,
                    guiHeight - 22 - 1, 0, 22, 24, 22);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }

        int seed = 1;
        int itemY = guiHeight - 19;
        for (int i = 0; i < 9; i++) {
            int itemX = screenCenter - 90 + i * 20 + 2;
            renderSlot(graphics, partialTick, player, player.getInventory().items.get(i), itemX, itemY, seed++);
        }

        if (mc.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR && mc.player != null) {
            float strength = mc.player.getAttackStrengthScale(0.0F);
            if (strength < 1.0F) {
                int indY = guiHeight - 20;
                int indX = offhandArm == HumanoidArm.RIGHT ? screenCenter - 91 - 22 : screenCenter + 91 + 6;
                int progress = (int) (strength * 19.0F);

                graphics.pose().pushPose();
                try {
                    RenderSystem.enableBlend();
                    RenderSystem.defaultBlendFunc();
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    graphics.blit(GUI_ICONS_LOCATION, indX, indY, 0, 94, 18, 18);
                    graphics.blit(GUI_ICONS_LOCATION, indX, indY + 18 - progress, 18, 112 - progress, 18, progress);
                } finally {
                    RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                    RenderSystem.disableBlend();
                    graphics.pose().popPose();
                }
            }
        }
    }

    public static void renderOffhand(GuiGraphics graphics, float partialTick, float zOffset) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.getCameraEntity() instanceof Player player)) return;

        ItemStack offhand = player.getOffhandItem();
        if (offhand.isEmpty()) return;

        HumanoidArm offhandArm = player.getMainArm().getOpposite();
        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();
        int itemY = guiHeight - 19;
        int offhandX = offhandArm == HumanoidArm.LEFT ? screenCenter - 91 - 26 : screenCenter + 91 + 10;

        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, zOffset);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            if (offhandArm == HumanoidArm.LEFT) {
                graphics.blit(HUD_OFFHAND_LEFT,
                        screenCenter - 123, guiHeight - 25, 0, 0,
                        OFFHAND_TEX_WIDTH, OFFHAND_TEX_HEIGHT, OFFHAND_TEX_WIDTH, OFFHAND_TEX_HEIGHT);
            } else {
                graphics.blit(HUD_OFFHAND_RIGHT,
                        screenCenter + 96, guiHeight - 25, 0, 0,
                        OFFHAND_TEX_WIDTH, OFFHAND_TEX_HEIGHT, OFFHAND_TEX_WIDTH, OFFHAND_TEX_HEIGHT);
            }
            renderSlot(graphics, partialTick, player, offhand, offhandX, itemY, 10);
            graphics.flush();
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    public static void renderInfoBar(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return;

        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();
        int bgLeft = screenCenter - 91;
        int bgTop = guiHeight - 39;
        int fillLeft = screenCenter - 78;
        int fillTop = guiHeight - 29;

        PlayerRideableJumping vehicle = player.jumpableVehicle();
        if (vehicle != null) {
            graphics.pose().pushPose();
            try {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                graphics.blit(HUD_XP_BACKGROUND,
                        bgLeft, bgTop, 0, 0,
                        XP_BG_WIDTH, XP_BG_HEIGHT, XP_BG_WIDTH, XP_BG_HEIGHT);
                if (vehicle.getJumpCooldown() > 0) {
                    graphics.blit(HUD_JUMP_BAR_COOLDOWN,
                            fillLeft, fillTop, 0, 0,
                            XP_FILL_WIDTH, XP_FILL_HEIGHT, XP_FILL_WIDTH, XP_FILL_HEIGHT);
                } else {
                    int filled = Mth.clamp(Mth.floor(player.getJumpRidingScale() * XP_FILL_WIDTH), 0, XP_FILL_WIDTH);
                    if (filled > 0) {
                        graphics.blit(HUD_JUMP_BAR,
                                fillLeft, fillTop, 0, 0,
                                filled, XP_FILL_HEIGHT, XP_FILL_WIDTH, XP_FILL_HEIGHT);
                    }
                }
            } finally {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
                graphics.pose().popPose();
            }
            return;
        }

        if (mc.gameMode.hasExperience()) {
            graphics.pose().pushPose();
            try {
                RenderSystem.enableBlend();
                RenderSystem.defaultBlendFunc();
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                graphics.blit(HUD_XP_BACKGROUND,
                        bgLeft, bgTop, 0, 0,
                        XP_BG_WIDTH, XP_BG_HEIGHT, XP_BG_WIDTH, XP_BG_HEIGHT);
                if (player.getXpNeededForNextLevel() > 0) {
                    int filled = Math.min(XP_FILL_WIDTH, (int) (player.experienceProgress * (float) (XP_FILL_WIDTH + 1)));
                    if (filled > 0) {
                        graphics.blit(HUD_XP_BAR,
                                fillLeft, fillTop, 0, 0,
                                filled, XP_FILL_HEIGHT, XP_FILL_WIDTH, XP_FILL_HEIGHT);
                    }
                }
            } finally {
                RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
                RenderSystem.disableBlend();
                graphics.pose().popPose();
            }
        }
    }

    public static void renderExperienceLevel(GuiGraphics graphics) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return;
        int level = player.experienceLevel;
        if (!mc.gameMode.hasExperience() || level <= 0) return;

        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();

        graphics.pose().pushPose();
        try {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(HUD_LEVEL_BADGE,
                    screenCenter - LEVEL_BADGE_WIDTH / 2, guiHeight - 45, 0, 0,
                    LEVEL_BADGE_WIDTH, LEVEL_BADGE_HEIGHT, LEVEL_BADGE_WIDTH, LEVEL_BADGE_HEIGHT);

            Font font = mc.font;
            Component text = Component.literal(String.valueOf(level));
            int textX = screenCenter - font.width(text) / 2;
            int textY = guiHeight - 42;
            graphics.drawString(font, text, textX + 1, textY, 0xFF10141F, false);
            graphics.drawString(font, text, textX - 1, textY, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY + 1, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY - 1, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY, 0xFFCFFF70, false);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    private static void renderSlot(GuiGraphics graphics, float partialTick,
                                   Player player, ItemStack stack, int x, int y, int seed) {
        if (stack.isEmpty()) return;
        float pop = (float) stack.getPopTime() - partialTick;
        graphics.pose().pushPose();
        try {
            if (pop > 0.0F) {
                float squeeze = 1.0F + pop / 5.0F;
                graphics.pose().translate((float) (x + 8), (float) (y + 12), 0.0F);
                graphics.pose().scale(1.0F / squeeze, (squeeze + 1.0F) / 2.0F, 1.0F);
                graphics.pose().translate((float) (-(x + 8)), (float) (-(y + 12)), 0.0F);
            }
            graphics.renderItem(player, stack, x, y, seed);
        } finally {
            graphics.pose().popPose();
        }
        graphics.renderItemDecorations(Minecraft.getInstance().font, stack, x, y);
        RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    public static void renderHotbarPreview(GuiGraphics graphics) {
        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, -90.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(HUD_HOTBAR,
                    screenCenter - 97, guiHeight - 25, 0, 0,
                    HOTBAR_TEX_WIDTH, HOTBAR_TEX_HEIGHT, HOTBAR_TEX_WIDTH, HOTBAR_TEX_HEIGHT);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    public static void renderXpBarPreview(GuiGraphics graphics, float zOffset) {
        int screenCenter = graphics.guiWidth() / 2;
        int guiHeight = graphics.guiHeight();
        int bgLeft = screenCenter - 91;
        int bgTop = guiHeight - 39;
        int fillLeft = screenCenter - 78;
        int fillTop = guiHeight - 29;
        int filled = (int) (XP_FILL_WIDTH * 0.65F);

        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, zOffset);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.blit(HUD_XP_BACKGROUND,
                    bgLeft, bgTop, 0, 0,
                    XP_BG_WIDTH, XP_BG_HEIGHT, XP_BG_WIDTH, XP_BG_HEIGHT);
            graphics.blit(HUD_XP_BAR,
                    fillLeft, fillTop, 0, 0,
                    filled, XP_FILL_HEIGHT, XP_FILL_WIDTH, XP_FILL_HEIGHT);
            graphics.blit(HUD_LEVEL_BADGE,
                    screenCenter - LEVEL_BADGE_WIDTH / 2, guiHeight - 45, 0, 0,
                    LEVEL_BADGE_WIDTH, LEVEL_BADGE_HEIGHT, LEVEL_BADGE_WIDTH, LEVEL_BADGE_HEIGHT);

            Font font = Minecraft.getInstance().font;
            Component text = Component.literal("30");
            int textX = screenCenter - font.width(text) / 2;
            int textY = guiHeight - 42;
            graphics.drawString(font, text, textX + 1, textY, 0xFF10141F, false);
            graphics.drawString(font, text, textX - 1, textY, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY + 1, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY - 1, 0xFF10141F, false);
            graphics.drawString(font, text, textX, textY, 0xFFCFFF70, false);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }
}
