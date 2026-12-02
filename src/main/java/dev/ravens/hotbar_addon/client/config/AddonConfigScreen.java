package dev.ravens.hotbar_addon.client.config;

import dev.ravens.hotbar_addon.AddonConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

public final class AddonConfigScreen extends Screen {

    private final Screen parent;

    private CycleButton<Boolean> customHotbarButton;
    private CycleButton<Boolean> customXpBarButton;
    private CycleButton<Boolean> xpBarOnTopButton;
    private CycleButton<Boolean> offhandOnTopButton;
    private CycleButton<Boolean> animatedOrbsButton;
    private CycleButton<Boolean> alwaysShowAirButton;
    private CycleButton<Boolean> alwaysShowManaButton;

    public AddonConfigScreen(Screen parent) {
        super(Component.translatable("screen.ravens_hotbar_addon.config.title"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int gap = 8;
        int colWidth = Math.min(185, Math.max(130, (this.width - 24 - gap) / 2));
        int totalWidth = colWidth * 2 + gap;
        int leftX = (this.width - totalWidth) / 2;
        int rightX = leftX + colWidth + gap;
        int buttonHeight = 20;
        int rowSpacing = 24;
        int startY = Math.max(44, this.height / 6 + 6);

        this.customHotbarButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.isCustomHotbarEnabled())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.enable_custom_hotbar.tooltip")))
                        .create(leftX, startY, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.enable_custom_hotbar"),
                                (btn, value) -> AddonConfig.setCustomHotbarEnabled(value))
        );

        this.customXpBarButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.isCustomXpBarEnabled())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.enable_custom_xp_bar.tooltip")))
                        .create(rightX, startY, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.enable_custom_xp_bar"),
                                (btn, value) -> AddonConfig.setCustomXpBarEnabled(value))
        );

        this.xpBarOnTopButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.isXpBarOnTop())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.xp_bar_on_top.tooltip")))
                        .create(leftX, startY + rowSpacing, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.xp_bar_on_top"),
                                (btn, value) -> AddonConfig.setXpBarOnTop(value))
        );

        this.offhandOnTopButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.isOffhandOnTop())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.offhand_on_top.tooltip")))
                        .create(rightX, startY + rowSpacing, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.offhand_on_top"),
                                (btn, value) -> AddonConfig.setOffhandOnTop(value))
        );

        this.animatedOrbsButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.isAnimatedOrbsEnabled())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.enable_animated_orbs.tooltip")))
                        .create(leftX, startY + rowSpacing * 2, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.enable_animated_orbs"),
                                (btn, value) -> AddonConfig.setAnimatedOrbsEnabled(value))
        );

        this.alwaysShowAirButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.alwaysShowAirOrb())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.always_show_air_orb.tooltip")))
                        .create(rightX, startY + rowSpacing * 2, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.always_show_air_orb"),
                                (btn, value) -> AddonConfig.setAlwaysShowAirOrb(value))
        );

        this.alwaysShowManaButton = this.addRenderableWidget(
                CycleButton.onOffBuilder(AddonConfig.alwaysShowManaOrb())
                        .withTooltip(val -> Tooltip.create(Component.translatable("config.ravens_hotbar_addon.always_show_mana_orb.tooltip")))
                        .create(leftX, startY + rowSpacing * 3, colWidth, buttonHeight,
                                Component.translatable("config.ravens_hotbar_addon.always_show_mana_orb"),
                                (btn, value) -> AddonConfig.setAlwaysShowManaOrb(value))
        );

        this.addRenderableWidget(
                Button.builder(Component.translatable("config.ravens_hotbar_addon.edit_orb_positions"), btn -> {
                            if (this.minecraft != null) {
                                this.minecraft.setScreen(new OrbPositionEditorScreen(this));
                            }
                        })
                        .tooltip(Tooltip.create(Component.translatable("config.ravens_hotbar_addon.edit_orb_positions.tooltip")))
                        .bounds(rightX, startY + rowSpacing * 3, colWidth, buttonHeight)
                        .build()
        );

        int footerY = Math.min(this.height - 28, startY + rowSpacing * 4 + 14);

        this.addRenderableWidget(
                Button.builder(Component.translatable("config.ravens_hotbar_addon.reset_defaults"), btn -> {
                            AddonConfig.resetDefaults();
                            this.customHotbarButton.setValue(AddonConfig.isCustomHotbarEnabled());
                            this.customXpBarButton.setValue(AddonConfig.isCustomXpBarEnabled());
                            this.xpBarOnTopButton.setValue(AddonConfig.isXpBarOnTop());
                            this.offhandOnTopButton.setValue(AddonConfig.isOffhandOnTop());
                            this.animatedOrbsButton.setValue(AddonConfig.isAnimatedOrbsEnabled());
                            this.alwaysShowAirButton.setValue(AddonConfig.alwaysShowAirOrb());
                            this.alwaysShowManaButton.setValue(AddonConfig.alwaysShowManaOrb());
                        })
                        .bounds(leftX, footerY, colWidth, buttonHeight)
                        .build()
        );

        this.addRenderableWidget(
                Button.builder(CommonComponents.GUI_DONE, btn -> this.onClose())
                        .bounds(rightX, footerY, colWidth, buttonHeight)
                        .build()
        );
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.ravens_hotbar_addon.config.subtitle"),
                this.width / 2, 28, 0xA0A0A0);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public void onClose() {
        AddonConfig.save();
        if (this.minecraft != null) {
            this.minecraft.setScreen(this.parent);
        }
    }
}
