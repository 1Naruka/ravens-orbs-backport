package dev.ravens.hotbar_addon.client.anim;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.ravens.hotbar_addon.client.orb.OrbConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

public final class OrbRenderUtil {

    public static final long FADE_HOLD_DURATION = 1500L;
    public static final long BAR_FADEOUT_DURATION = 1500L;
    public static final long TEXT_FADEOUT_DURATION = 500L;

    private OrbRenderUtil() {}

    public static long textDisplayDuration() {
        return FADE_HOLD_DURATION + TEXT_FADEOUT_DURATION;
    }

    public static int whiteWithAlpha(float alpha) {
        int a = Math.max(0, Math.min(255, (int) (alpha * 255.0f)));
        return (a << 24) | 0xFFFFFF;
    }

    public static void renderText(float current, float max, GuiGraphics graphics,
                                  int baseX, int baseY, float textScale, int color,
                                  OrbConfig.HorizontalAlignment alignment, float visibleFraction) {
        if (visibleFraction <= 0.0f) return;
        Minecraft minecraft = Minecraft.getInstance();
        float finalScale = Math.max(0.05f, textScale);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.scale(finalScale, finalScale, 1.0f);
            int scaledX = (int) (baseX / finalScale);
            int scaledY = (int) (baseY / finalScale) - (minecraft.font.lineHeight / 2);

            String textStr = ((int) current) + " / " + ((int) max);
            Component component = Component.literal(textStr);
            int totalTextWidth = minecraft.font.width(textStr);

            int actualX = switch (alignment) {
                case CENTER -> scaledX - (totalTextWidth / 2);
                case RIGHT -> scaledX - totalTextWidth;
                case LEFT -> scaledX;
            };

            if (visibleFraction < 1.0f) {
                int leftX = (int) Math.floor(actualX * finalScale) - 1;
                int rightX = (int) Math.ceil((actualX + totalTextWidth + 1) * finalScale) + 1;
                int topY = (int) Math.floor(scaledY * finalScale);
                int bottomY = (int) Math.ceil((scaledY + minecraft.font.lineHeight + 1) * finalScale);
                int totalHeight = Math.max(1, bottomY - topY);
                int visibleRows = Math.round(totalHeight * visibleFraction);
                if (visibleRows > 0) {
                    graphics.enableScissor(leftX, bottomY - visibleRows, rightX, bottomY);
                    try {
                        graphics.drawString(minecraft.font, component, actualX, scaledY, color, true);
                    } finally {
                        graphics.disableScissor();
                    }
                }
            } else {
                graphics.drawString(minecraft.font, component, actualX, scaledY, color, true);
            }
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            pose.popPose();
        }
    }

    public static void renderAdditionText(String text, GuiGraphics graphics,
                                          int baseX, int baseY, float textScale, int color,
                                          OrbConfig.HorizontalAlignment alignment) {
        Minecraft minecraft = Minecraft.getInstance();
        float finalScale = Math.max(0.05f, textScale);

        PoseStack pose = graphics.pose();
        pose.pushPose();
        try {
            pose.scale(finalScale, finalScale, 1.0f);
            int scaledX = (int) (baseX / finalScale);
            int yPos = (int) (baseY / finalScale) - (minecraft.font.lineHeight / 2);

            int textWidth = minecraft.font.width(text);
            int actualX = switch (alignment) {
                case CENTER -> scaledX - (textWidth / 2);
                case RIGHT -> scaledX - textWidth;
                case LEFT -> scaledX;
            };

            graphics.drawString(minecraft.font, text, actualX, yPos, color, true);
        } finally {
            RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
            pose.popPose();
        }
    }
}
