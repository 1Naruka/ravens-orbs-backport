package dev.ravens.hotbar_addon.client.orb;

import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import dev.ravens.hotbar_addon.client.anim.NineSliceRenderer;
import dev.ravens.hotbar_addon.client.anim.OrbRenderUtil;
import dev.ravens.hotbar_addon.client.anim.OrbTickHandler;
import dev.ravens.hotbar_addon.client.compat.AppleSkinBridge;
import dev.ravens.hotbar_addon.client.compat.FarmersDelightBridge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public final class HealthOrbRenderer extends AbstractOrbRenderer {

    public static final HealthOrbRenderer INSTANCE = new HealthOrbRenderer();

    private static final OrbConfig CONFIG = new OrbConfig(
            64, 66, 0, 0,
            46, 46, 14, 9,
            64, 66, 0, 0,
            14, 9, 46, 46, 0.5f,
            0xFFFFFF, 200, OrbConfig.HorizontalAlignment.CENTER,
            -62, -26,
            OrbConfig.AnchorPlacement.HEALTH,
            true, true,
            OrbConfig.BarVisibility.ALWAYS,
            OrbConfig.FillDirection.VERTICAL,
            OrbConfig.TextBehavior.WHEN_NOT_FULL
    );

    private static final ResourceLocation FATAL_POISON_EFFECT = new ResourceLocation("more_rpg_classes", "fatal_poison");
    private static final ResourceLocation TIPSY_EFFECT = new ResourceLocation("brewinandchewin", "tipsy");
    private static final ResourceLocation EXUDATION_EFFECT = new ResourceLocation("dungeonsdelight", "exudation");
    private static final ResourceLocation DEFENSIVE_FIELD_EFFECT = new ResourceLocation("raven_dnd_origins", "defensive_field");

    private static final ResourceLocation BACKGROUND_ID = RavensHotbarAddon.loc("textures/gui/health_background.png");
    private static final ResourceLocation FOREGROUND_ID = RavensHotbarAddon.loc("textures/gui/health_foreground.png");
    private static final ResourceLocation BAR_NORMAL = RavensHotbarAddon.loc("textures/gui/health_bar.png");
    private static final ResourceLocation BAR_POISON = RavensHotbarAddon.loc("textures/gui/health_bar_poisoned.png");
    private static final ResourceLocation BAR_WITHER = RavensHotbarAddon.loc("textures/gui/health_bar_withered.png");
    private static final ResourceLocation BAR_FROZEN = RavensHotbarAddon.loc("textures/gui/health_bar_frozen.png");
    private static final ResourceLocation BAR_TIPSY = RavensHotbarAddon.loc("textures/gui/health_bar_tipsy.png");

    private static final ResourceLocation ABSORPTION_BAR = RavensHotbarAddon.loc("textures/gui/absorption_bar.png");
    private static final ResourceLocation ABSORPTION_BAR_EXUDATION = RavensHotbarAddon.loc("textures/gui/absorption_bar_exudation.png");
    private static final ResourceLocation ABSORPTION_BAR_DEFENSIVE_FIELD = RavensHotbarAddon.loc("textures/gui/absorption_bar_defensive_field.png");
    private static final ResourceLocation REGENERATION_OVERLAY = RavensHotbarAddon.loc("textures/gui/regeneration_overlay.png");
    private static final ResourceLocation HARDCORE_OVERLAY = RavensHotbarAddon.loc("textures/gui/hardcore_overlay.png");
    private static final ResourceLocation COMFORT_OVERLAY = RavensHotbarAddon.loc("textures/gui/comfort_overlay.png");

    private HealthOrbRenderer() {}

    @Override
    public OrbType orbType() {
        return OrbType.HEALTH;
    }

    @Override
    protected OrbConfig config() {
        return CONFIG;
    }

    @Override
    protected ResourceLocation previewBarTexture() {
        return BAR_NORMAL;
    }

    @Override
    protected ResourceLocation backgroundTexture() {
        return BACKGROUND_ID;
    }

    @Override
    protected ResourceLocation foregroundTexture() {
        return FOREGROUND_ID;
    }

    @Override
    protected AnimationMetadata.AnimationData barAnimation() {
        return AnimationMetadataCache.getHealthBarAnimation();
    }

    @Override
    protected AnimationMetadata.ScalingInfo backgroundScaling() {
        return AnimationMetadataCache.getScalingOrLoad(BACKGROUND_ID, AnimationMetadata.TextureType.BACKGROUND);
    }

    @Override
    protected AnimationMetadata.ScalingInfo foregroundScaling() {
        return AnimationMetadataCache.getScalingOrLoad(FOREGROUND_ID, AnimationMetadata.TextureType.FOREGROUND);
    }

    @Override
    protected ResourceLocation barTexture(Player player, float current, float max) {
        if (player.hasEffect(MobEffects.POISON) || hasEffectById(player, FATAL_POISON_EFFECT)) return BAR_POISON;
        if (player.hasEffect(MobEffects.WITHER)) return BAR_WITHER;
        if (player.isFullyFrozen()) return BAR_FROZEN;
        if (hasEffectById(player, TIPSY_EFFECT)) return BAR_TIPSY;
        return BAR_NORMAL;
    }

    @Override
    protected float currentValue(Player player) {
        return player.getHealth();
    }

    @Override
    protected float maxValue(Player player) {
        return player.getMaxHealth();
    }

    @Override
    protected boolean smartFadeTrigger(Player player, float current, float max) {
        return current >= max && player.getAbsorptionAmount() <= 0.0f;
    }

    @Override
    protected float effectiveBarMax(Player player, float current, float max) {
        float abs = player.getAbsorptionAmount();
        return abs > 0.0f ? max + abs : max;
    }

    @Override
    protected void renderBetweenBarAndForeground(GuiGraphics graphics, Player player,
                                                 float current, float max, OrbConfig.ScreenRect barRect,
                                                 int animOffset, AnimationMetadata.AnimationData animData) {
        int previewShift = 0;
        ItemStack heldFood = ItemStack.EMPTY;
        float restoreAmount = 0.0f;
        if (AppleSkinBridge.isLoaded()) {
            heldFood = AppleSkinBridge.pickHeldFood(player);
            if (!heldFood.isEmpty()) {
                restoreAmount = AppleSkinBridge.getEstimatedHealthRestoration(player, heldFood);
                previewShift = restorePreviewWidth(player, current, max, restoreAmount, barRect);
            }
        }

        renderSqueezeAbsorption(graphics, player, current, max, barRect, previewShift);

        if (!heldFood.isEmpty() && restoreAmount > 0.0f) {
            renderRestorePreviewChunk(graphics, player, current, max, restoreAmount, barRect, animOffset, animData);
        }
    }

    private void renderSqueezeAbsorption(GuiGraphics graphics, Player player,
                                         float current, float max, OrbConfig.ScreenRect barRect, int previewShift) {
        float absorption = player.getAbsorptionAmount();
        if (absorption <= 0.0f) return;
        float denom = max + absorption;
        if (denom <= 0.0f) return;

        ResourceLocation absorptionBarTex = hasEffectById(player, EXUDATION_EFFECT)
                ? ABSORPTION_BAR_EXUDATION
                : hasEffectById(player, DEFENSIVE_FIELD_EFFECT)
                ? ABSORPTION_BAR_DEFENSIVE_FIELD
                : ABSORPTION_BAR;
        AnimationMetadata.AnimationData animData = AnimationMetadataCache.getAbsorptionBarAnimation();
        int absAnimOffset = AnimationMetadata.calculateAnimationOffset(animData, currentTicks());
        int tint = OrbRenderUtil.whiteWithAlpha(currentAlpha());

        int healthFilled = (int) (barRect.height() * (current / denom));
        int combinedFilled = (int) (barRect.height() * ((current + absorption) / denom));
        int absFilled = combinedFilled - healthFilled;
        if (absFilled <= 0) return;

        paintFillSpan(graphics, absorptionBarTex, barRect, true, false, absAnimOffset,
                animData.textureWidth, animData.textureHeight,
                healthFilled + previewShift, combinedFilled + previewShift, true, true, tint);
    }

    @Override
    protected void renderBarOverlays(GuiGraphics graphics, Player player,
                                     float current, float max, OrbConfig.ScreenRect barRect, float alpha) {
        if (player.hasEffect(MobEffects.REGENERATION)) {
            float pulse = OrbTickHandler.getOverlayFlashAlpha();
            AnimationMetadata.TextureDimensions dims = AnimationMetadataCache.getTextureDimensions(REGENERATION_OVERLAY);
            NineSliceRenderer.renderWithScaling(graphics, REGENERATION_OVERLAY,
                    AnimationMetadataCache.getScalingOrLoad(REGENERATION_OVERLAY, AnimationMetadata.TextureType.OVERLAY_ANIMATED),
                    barRect.x(), barRect.y(), barRect.width(), barRect.height(),
                    dims.width, dims.height, OrbRenderUtil.whiteWithAlpha(pulse * alpha));
        }

        if (FarmersDelightBridge.hasComfort(player)) {
            AnimationMetadata.TextureDimensions dims = AnimationMetadataCache.getTextureDimensions(COMFORT_OVERLAY);
            NineSliceRenderer.renderWithScaling(graphics, COMFORT_OVERLAY,
                    AnimationMetadataCache.getScalingOrLoad(COMFORT_OVERLAY, AnimationMetadata.TextureType.OVERLAY_ANIMATED),
                    barRect.x(), barRect.y(), barRect.width(), barRect.height(),
                    dims.width, dims.height, OrbRenderUtil.whiteWithAlpha(alpha));
        }
    }

    @Override
    protected void renderBackgroundOverlays(GuiGraphics graphics, Player player,
                                            OrbConfig.ScreenRect complexRect, float alpha) {
        if (player.level().getLevelData().isHardcore()) {
            AnimationMetadata.TextureDimensions dims = AnimationMetadataCache.getTextureDimensions(HARDCORE_OVERLAY);
            NineSliceRenderer.renderWithScaling(graphics, HARDCORE_OVERLAY,
                    AnimationMetadataCache.getScalingOrLoad(HARDCORE_OVERLAY, AnimationMetadata.TextureType.OVERLAY_STATIC),
                    complexRect.x(), complexRect.y(), complexRect.width(), complexRect.height(),
                    dims.width, dims.height, OrbRenderUtil.whiteWithAlpha(alpha));
        }
    }

    @Override
    protected void renderAuxiliaryText(GuiGraphics graphics, Player player, float alpha) {
        float absorption = player.getAbsorptionAmount();
        if (absorption <= 0.0f) return;
        if (!shouldRenderText(currentValue(player), maxValue(player))) return;

        OrbConfig.ScreenRect complex = getComplexRect(CONFIG);
        int baseX = complex.x() + 22 + 7;
        int y = complex.y() + 33 + 4;
        int textAlpha = Math.max(10, Math.min(255, (int) (200 * alpha)));
        int color = (textAlpha << 24) | 0xFFFFFF;
        OrbRenderUtil.renderAdditionText("+" + (int) absorption, graphics, baseX, y, 0.5f, color,
                OrbConfig.HorizontalAlignment.CENTER);
    }

    private static boolean hasEffectById(Player player, ResourceLocation id) {
        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(id);
        return effect != null && player.hasEffect(effect);
    }
}
