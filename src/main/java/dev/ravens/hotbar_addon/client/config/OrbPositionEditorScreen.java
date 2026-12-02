package dev.ravens.hotbar_addon.client.config;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.client.CustomHudRenderer;
import dev.ravens.hotbar_addon.client.orb.AbstractOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.AirOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.ArmorOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.HealthOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.ManaOrbRenderer;
import dev.ravens.hotbar_addon.client.orb.OrbConfig;
import dev.ravens.hotbar_addon.client.orb.StaminaOrbRenderer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

public final class OrbPositionEditorScreen extends Screen {

    private static final AbstractOrbRenderer[] RENDER_ORDER = {
            HealthOrbRenderer.INSTANCE,
            ManaOrbRenderer.INSTANCE,
            StaminaOrbRenderer.INSTANCE,
            ArmorOrbRenderer.INSTANCE,
            AirOrbRenderer.INSTANCE
    };

    private static final int DIM_COLOR = 0x66000000;
    private static final int BANNER_BG = 0xD012161E;
    private static final int BANNER_BORDER = 0xFF475264;
    private static final int SELECT_OUTLINE = 0xFFFFD84D;
    private static final int SELECT_FILL = 0x22FFD84D;
    private static final int HOVER_OUTLINE = 0xB8FFFFFF;
    private static final int HOVER_FILL = 0x18FFFFFF;

    private final Screen parent;
    private final int[] draftX = new int[OrbType.values().length];
    private final int[] draftY = new int[OrbType.values().length];

    private OrbType selected = OrbType.HEALTH;
    private OrbType dragging;
    private int dragStartMouseX;
    private int dragStartMouseY;
    private int dragStartOffsetX;
    private int dragStartOffsetY;

    public OrbPositionEditorScreen(Screen parent) {
        super(Component.translatable("screen.ravens_hotbar_addon.editor.title"));
        this.parent = parent;
        for (OrbType type : OrbType.values()) {
            draftX[type.ordinal()] = AddonConfig.getOrbOffsetX(type);
            draftY[type.ordinal()] = AddonConfig.getOrbOffsetY(type);
        }
    }

    @Override
    protected void init() {
        int btnHeight = 20;
        int gap = 6;
        int saveW = 76;
        int resetW = 114;
        int cancelW = 76;
        int totalW = saveW + resetW + cancelW + gap * 2;
        int startX = (this.width - totalW) / 2;
        int btnY = 52;

        this.addRenderableWidget(
                Button.builder(Component.translatable("screen.ravens_hotbar_addon.editor.save"), btn -> saveAndClose())
                        .bounds(startX, btnY, saveW, btnHeight)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(Component.translatable("screen.ravens_hotbar_addon.editor.reset"), btn -> resetDrafts())
                        .bounds(startX + saveW + gap, btnY, resetW, btnHeight)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_CANCEL, btn -> onClose())
                        .bounds(startX + saveW + resetW + gap * 2, btnY, cancelW, btnHeight)
                        .build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (this.minecraft != null && this.minecraft.level != null) {
            graphics.fill(0, 0, this.width, this.height, DIM_COLOR);
        } else {
            this.renderBackground(graphics);
        }

        if (AddonConfig.isCustomHotbarEnabled()) {
            CustomHudRenderer.renderHotbarPreview(graphics);
        }

        boolean showXp = AddonConfig.isCustomXpBarEnabled();
        boolean xpOnTop = AddonConfig.isXpBarOnTop();
        if (showXp && !xpOnTop) {
            CustomHudRenderer.renderXpBarPreview(graphics, -50.0F);
        }

        float ticks = (System.currentTimeMillis() % 1_000_000L) / 50.0F;
        for (AbstractOrbRenderer renderer : RENDER_ORDER) {
            int idx = renderer.orbType().ordinal();
            renderer.renderPreview(graphics, draftX[idx], draftY[idx], ticks);
        }

        if (showXp && xpOnTop) {
            CustomHudRenderer.renderXpBarPreview(graphics, 100.0F);
        }

        OrbType hovered = dragging != null ? dragging : pickOrbAt(mouseX, mouseY);
        renderOrbHighlights(graphics, hovered);
        renderBanner(graphics);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void renderOrbHighlights(GuiGraphics graphics, OrbType hovered) {
        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, 220.0F);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);

            for (AbstractOrbRenderer renderer : RENDER_ORDER) {
                OrbType type = renderer.orbType();
                boolean isSelected = type == selected;
                boolean isHovered = type == hovered;
                if (!isSelected && !isHovered) continue;

                OrbConfig.ScreenRect rect = boundsOf(renderer);
                int fill = isSelected ? SELECT_FILL : HOVER_FILL;
                int outline = isSelected ? SELECT_OUTLINE : HOVER_OUTLINE;
                graphics.fill(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(), fill);
                graphics.renderOutline(rect.x() - 1, rect.y() - 1, rect.width() + 2, rect.height() + 2, outline);
            }
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            RenderSystem.disableBlend();
            graphics.pose().popPose();
        }
    }

    private void renderBanner(GuiGraphics graphics) {
        int bannerW = Math.min(this.width - 16, 320);
        int bannerX = (this.width - bannerW) / 2;
        int bannerY = 6;
        int bannerH = 40;

        graphics.pose().pushPose();
        try {
            graphics.pose().translate(0.0F, 0.0F, 240.0F);
            graphics.fill(bannerX, bannerY, bannerX + bannerW, bannerY + bannerH, BANNER_BG);
            graphics.renderOutline(bannerX, bannerY, bannerW, bannerH, BANNER_BORDER);

            int centerX = this.width / 2;
            graphics.drawCenteredString(this.font, this.title, centerX, bannerY + 4, 0xFFFFFF);

            int idx = selected.ordinal();
            Component coords = Component.translatable(
                    "screen.ravens_hotbar_addon.editor.coords",
                    Component.translatable(selected.translationKey()),
                    draftX[idx],
                    draftY[idx]
            );
            graphics.drawCenteredString(this.font, coords, centerX, bannerY + 16, 0xFFFFD84D);

            Component hint = Component.translatable("screen.ravens_hotbar_addon.editor.hint");
            graphics.drawCenteredString(this.font, hint, centerX, bannerY + 28, 0xFFB8C0CC);
        } finally {
            RenderSystem.setShaderColor(1.0F, 1.0F, 1.0F, 1.0F);
            graphics.pose().popPose();
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (button == 0) {
            OrbType hit = pickOrbAt(mouseX, mouseY);
            if (hit != null) {
                selected = hit;
                dragging = hit;
                dragStartMouseX = (int) Math.round(mouseX);
                dragStartMouseY = (int) Math.round(mouseY);
                dragStartOffsetX = draftX[hit.ordinal()];
                dragStartOffsetY = draftY[hit.ordinal()];
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (button == 0 && dragging != null) {
            int dx = (int) Math.round(mouseX) - dragStartMouseX;
            int dy = (int) Math.round(mouseY) - dragStartMouseY;
            int idx = dragging.ordinal();
            draftX[idx] = clampOffset(dragStartOffsetX + dx);
            draftY[idx] = clampOffset(dragStartOffsetY + dy);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (button == 0 && dragging != null) {
            dragging = null;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        if (selected != null) {
            int step = hasShiftDown() ? 5 : 1;
            int idx = selected.ordinal();
            switch (keyCode) {
                case GLFW.GLFW_KEY_LEFT -> {
                    draftX[idx] = clampOffset(draftX[idx] - step);
                    return true;
                }
                case GLFW.GLFW_KEY_RIGHT -> {
                    draftX[idx] = clampOffset(draftX[idx] + step);
                    return true;
                }
                case GLFW.GLFW_KEY_UP -> {
                    draftY[idx] = clampOffset(draftY[idx] - step);
                    return true;
                }
                case GLFW.GLFW_KEY_DOWN -> {
                    draftY[idx] = clampOffset(draftY[idx] + step);
                    return true;
                }
                default -> {}
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }

    private void saveAndClose() {
        for (OrbType type : OrbType.values()) {
            AddonConfig.setOrbOffset(type, draftX[type.ordinal()], draftY[type.ordinal()]);
        }
        AddonConfig.save();
        onClose();
    }

    private void resetDrafts() {
        for (int i = 0; i < draftX.length; i++) {
            draftX[i] = 0;
            draftY[i] = 0;
        }
    }

    private OrbType pickOrbAt(double mouseX, double mouseY) {
        for (int i = RENDER_ORDER.length - 1; i >= 0; i--) {
            AbstractOrbRenderer renderer = RENDER_ORDER[i];
            OrbConfig.ScreenRect rect = boundsOf(renderer);
            if (mouseX >= rect.x() && mouseX < rect.x() + rect.width()
                    && mouseY >= rect.y() && mouseY < rect.y() + rect.height()) {
                return renderer.orbType();
            }
        }
        return null;
    }

    private OrbConfig.ScreenRect boundsOf(AbstractOrbRenderer renderer) {
        int idx = renderer.orbType().ordinal();
        return renderer.getBounds(draftX[idx], draftY[idx]);
    }

    private static int clampOffset(int value) {
        return Mth.clamp(value, -AddonConfig.OFFSET_LIMIT, AddonConfig.OFFSET_LIMIT);
    }
}
