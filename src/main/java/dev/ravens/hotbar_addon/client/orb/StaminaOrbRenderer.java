package dev.ravens.hotbar_addon.client.orb;

import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.BaseModBridge;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import dev.ravens.hotbar_addon.client.anim.OrbRenderUtil;
import dev.ravens.hotbar_addon.client.compat.AppleSkinBridge;
import dev.ravens.hotbar_addon.client.compat.ResourceProviderResolver;
import dev.ravens.hotbar_addon.client.compat.StaminaProvider;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class StaminaOrbRenderer extends AbstractOrbRenderer {

    public static final StaminaOrbRenderer INSTANCE = new StaminaOrbRenderer();

    private static final OrbConfig CONFIG = new OrbConfig(
            64, 66, 0, 0,
            46, 46, 4, 9,
            64, 66, 0, 0,
            4, 9, 46, 46, 0.5f,
            0xFFFFFF, 200, OrbConfig.HorizontalAlignment.CENTER,
            -1, -26,
            OrbConfig.AnchorPlacement.HUNGER,
            true, true,
            OrbConfig.BarVisibility.ALWAYS,
            OrbConfig.FillDirection.VERTICAL,
            OrbConfig.TextBehavior.NEVER
    );

    private static final ResourceLocation BACKGROUND_ID = RavensHotbarAddon.loc("textures/gui/stamina_background.png");
    private static final ResourceLocation FOREGROUND_ID = RavensHotbarAddon.loc("textures/gui/stamina_foreground.png");
    private static final ResourceLocation BAR_DEFAULT = RavensHotbarAddon.loc("textures/gui/stamina_bar.png");
    private static final ResourceLocation BAR_CRITICAL = RavensHotbarAddon.loc("textures/gui/stamina_bar_critical.png");
    private static final ResourceLocation BAR_MOUNTED = RavensHotbarAddon.loc("textures/gui/stamina_bar_mounted.png");
    private static final ResourceLocation SATURATION_OVERLAY = RavensHotbarAddon.loc("textures/gui/saturation_overlay.png");
    private static final ResourceLocation EXTRA_STAMINA_BAR = RavensHotbarAddon.loc("textures/gui/extra_stamina_bar.png");
    private static final Map<String, ResourceLocation> BAR_TEXTURE_CACHE = new ConcurrentHashMap<>();

    private final List<FadingChunk> reserveChunks = new ArrayList<>();
    private float previousExtra = -1.0f;

    private StaminaOrbRenderer() {}

    @Override
    public OrbType orbType() {
        return OrbType.STAMINA;
    }

    @Override
    protected OrbConfig config() {
        return CONFIG;
    }

    @Override
    protected ResourceLocation previewBarTexture() {
        return BAR_DEFAULT;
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
        return AnimationMetadataCache.getStaminaBarAnimation();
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
    protected boolean shouldRender(Player player) {
        if (!super.shouldRender(player)) return false;
        if (currentMount(player) != null) return true;
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        return provider != null && provider.getMaxStamina(player) > 0.0f;
    }

    @Override
    protected float currentValue(Player player) {
        LivingEntity mount = currentMount(player);
        if (mount != null) return mount.getHealth();
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        return provider == null ? 0.0f : provider.getCurrentStamina(player);
    }

    @Override
    protected float maxValue(Player player) {
        LivingEntity mount = currentMount(player);
        if (mount != null) return mount.getMaxHealth();
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        return provider == null ? 0.0f : provider.getMaxStamina(player);
    }

    @Override
    protected ResourceLocation barTexture(Player player, float current, float max) {
        LivingEntity mount = currentMount(player);
        if (mount != null) {
            float ratio = max <= 0.0f ? 0.0f : current / max;
            return ratio <= 0.2f ? BAR_CRITICAL : BAR_MOUNTED;
        }
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        if (provider == null) return BAR_DEFAULT;
        return BAR_TEXTURE_CACHE.computeIfAbsent(
                provider.getBarTexture(player, current),
                name -> RavensHotbarAddon.loc("textures/gui/" + name + ".png"));
    }

    @Override
    protected boolean shouldFadeWhenFull(Player player, float current, float max) {
        return false;
    }

    @Override
    protected float effectiveBarMax(Player player, float current, float max) {
        if (currentMount(player) != null) return max;
        float extra = extraStamina(player);
        return extra > 0.0f ? max + extra : max;
    }

    @Override
    protected int leadingFillOffset(Player player, float current, float max, OrbConfig.ScreenRect barRect) {
        if (currentMount(player) != null) return 0;
        float extra = extraStamina(player);
        if (extra <= 0.0f) return 0;
        float denom = max + extra;
        if (denom <= 0.0f) return 0;
        int combined = (int) (barRect.height() * (current + extra) / denom);
        int filled = (int) (barRect.height() * current / denom);
        return combined - filled;
    }

    @Override
    protected void renderBetweenBarAndForeground(GuiGraphics graphics, Player player,
                                                 float current, float max, OrbConfig.ScreenRect barRect,
                                                 int animOffset, AnimationMetadata.AnimationData animData) {
        updateReserveTracking(player);
        if (currentMount(player) != null) return;

        renderSqueezeExtraStamina(graphics, player, current, max, barRect);
        renderReserveFadingChunks(barRect, graphics);

        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        if (provider == null || !provider.isFoodMode() || !AppleSkinBridge.isLoaded()) return;

        ItemStack held = AppleSkinBridge.pickHeldFood(player);
        if (held.isEmpty()) return;
        int restore = AppleSkinBridge.getFoodNutrition(player, held);
        if (restore > 0) {
            renderRestorePreviewChunk(graphics, player, current, max, restore, barRect, animOffset, animData);
        }
    }

    @Override
    protected void renderBarOverlays(GuiGraphics graphics, Player player,
                                     float current, float max, OrbConfig.ScreenRect barRect, float alpha) {
        if (currentMount(player) != null) return;
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        if (provider == null || !provider.isFoodMode() || !AppleSkinBridge.isLoaded()) return;

        float saturation = player.getFoodData().getSaturationLevel();
        if (saturation <= 0.0f || max <= 0.0f) return;
        float satRatio = Math.max(0.0f, Math.min(1.0f, saturation / max));
        int satHeight = (int) (barRect.height() * satRatio);
        if (satHeight <= 0) return;

        AnimationMetadata.TextureDimensions dims = AnimationMetadataCache.getTextureDimensions(SATURATION_OVERLAY);
        int yOffset = barRect.height() - satHeight;
        blitTinted(graphics, SATURATION_OVERLAY,
                barRect.x(), barRect.y() + yOffset, 0, yOffset,
                barRect.width(), satHeight, dims.width, dims.height,
                OrbRenderUtil.whiteWithAlpha(alpha));
    }

    private void updateReserveTracking(Player player) {
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        float extra = provider == null ? 0.0f : provider.getExtraStamina(player);

        Iterator<FadingChunk> it = reserveChunks.iterator();
        while (it.hasNext()) {
            FadingChunk chunk = it.next();
            if (chunk.isExpired() || extra >= chunk.endValue) it.remove();
        }

        if (previousExtra > 0.0f && extra < previousExtra) {
            if (reserveChunks.size() >= MAX_FADING_CHUNKS) reserveChunks.remove(0);
            float maxStamina = provider == null ? 0.0f : provider.getMaxStamina(player);
            int animOffset = AnimationMetadata.calculateAnimationOffset(
                    AnimationMetadataCache.getExtraStaminaBarAnimation(), currentTicks());
            reserveChunks.add(new FadingChunk(extra, previousExtra,
                    maxStamina + previousExtra, EXTRA_STAMINA_BAR, animOffset));
        }

        previousExtra = extra;
    }

    private void renderReserveFadingChunks(OrbConfig.ScreenRect barRect, GuiGraphics graphics) {
        OrbConfig cfg = config();
        paintFadingChunks(graphics, reserveChunks, barRect, true, 0,
                currentAlpha(), AnimationMetadataCache.getExtraStaminaBarAnimation(), cfg);
    }

    private void renderSqueezeExtraStamina(GuiGraphics graphics, Player player,
                                           float current, float max, OrbConfig.ScreenRect barRect) {
        int extraSize = leadingFillOffset(player, current, max, barRect);
        if (extraSize <= 0) return;

        AnimationMetadata.AnimationData animData = AnimationMetadataCache.getExtraStaminaBarAnimation();
        int extraAnimOffset = AnimationMetadata.calculateAnimationOffset(animData, currentTicks());
        int tint = OrbRenderUtil.whiteWithAlpha(currentAlpha());

        int yOffset = barRect.height() - extraSize;
        blitTinted(graphics, EXTRA_STAMINA_BAR, barRect.x(), barRect.y() + yOffset,
                0, extraAnimOffset + yOffset,
                barRect.width(), extraSize, animData.textureWidth, animData.textureHeight, tint);
    }

    private static float extraStamina(Player player) {
        StaminaProvider provider = ResourceProviderResolver.resolveActiveStaminaProvider(player);
        return provider == null ? 0.0f : provider.getExtraStamina(player);
    }

    public static LivingEntity currentMount(Player player) {
        if (player == null || !BaseModBridge.shouldMergeMountHealth()) return null;
        return player.getVehicle() instanceof LivingEntity living ? living : null;
    }
}
