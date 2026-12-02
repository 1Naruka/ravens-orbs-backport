package dev.ravens.hotbar_addon.client.orb;

import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import dev.ravens.hotbar_addon.client.compat.ManaProvider;
import dev.ravens.hotbar_addon.client.compat.ResourceProviderResolver;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class ManaOrbRenderer extends AbstractOrbRenderer {

    public static final ManaOrbRenderer INSTANCE = new ManaOrbRenderer();

    private static final int RESERVED_MANA_COLOR = 0x232323;
    private static final OrbConfig CONFIG_ALWAYS = buildConfig(OrbConfig.BarVisibility.ALWAYS);
    private static final OrbConfig CONFIG_SMART_FADE = buildConfig(OrbConfig.BarVisibility.SMART_FADE);

    private static final ResourceLocation BACKGROUND_ID = RavensHotbarAddon.loc("textures/gui/mana_background.png");
    private static final ResourceLocation FOREGROUND_ID = RavensHotbarAddon.loc("textures/gui/mana_foreground.png");
    private static final ResourceLocation BAR_ID = RavensHotbarAddon.loc("textures/gui/mana_bar.png");

    private ManaOrbRenderer() {}

    private static OrbConfig buildConfig(OrbConfig.BarVisibility visibility) {
        return new OrbConfig(
                39, 48, 0, 0,
                23, 30, 8, 14,
                39, 48, 0, 0,
                8, 17, 23, 30, 0.5f,
                0xFFFFFF, 200, OrbConfig.HorizontalAlignment.CENTER,
                -18, -28,
                OrbConfig.AnchorPlacement.HEALTH,
                true, true,
                visibility,
                OrbConfig.FillDirection.VERTICAL,
                OrbConfig.TextBehavior.NEVER
        );
    }

    @Override
    public OrbType orbType() {
        return OrbType.MANA;
    }

    @Override
    protected OrbConfig config() {
        return AddonConfig.alwaysShowManaOrb() ? CONFIG_ALWAYS : CONFIG_SMART_FADE;
    }

    @Override
    protected ResourceLocation previewBarTexture() {
        return BAR_ID;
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
    protected ResourceLocation barTexture(Player player, float current, float max) {
        return BAR_ID;
    }

    @Override
    protected AnimationMetadata.AnimationData barAnimation() {
        return AnimationMetadataCache.getManaBarAnimation();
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
        ManaProvider provider = ResourceProviderResolver.resolveActiveManaProvider(player);
        return provider != null && provider.getMaxMana(player) > 0.0f;
    }

    @Override
    protected float currentValue(Player player) {
        ManaProvider provider = ResourceProviderResolver.resolveActiveManaProvider(player);
        return provider == null ? 0.0f : (float) provider.getCurrentMana(player);
    }

    @Override
    protected float maxValue(Player player) {
        ManaProvider provider = ResourceProviderResolver.resolveActiveManaProvider(player);
        if (provider == null) return 0.0f;
        return provider.getMaxMana(player) * (1.0f + provider.getReservedMana());
    }

    @Override
    protected boolean shouldFadeWhenFull(Player player, float current, float max) {
        if (AddonConfig.alwaysShowManaOrb()) {
            return false;
        }
        ManaProvider provider = ResourceProviderResolver.resolveActiveManaProvider(player);
        if (provider == null) return true;
        if (provider.hasSpecificVisibilityLogic()) {
            return !provider.shouldDisplayBarOverride(player);
        }
        boolean forced = provider.forceShowBarConditions(player);
        boolean manaFull = provider.getCurrentMana(player) >= provider.getMaxMana(player);
        return !forced && manaFull;
    }

    @Override
    protected void renderBetweenBarAndForeground(GuiGraphics graphics, Player player,
                                                 float current, float max, OrbConfig.ScreenRect barRect,
                                                 int animOffset, AnimationMetadata.AnimationData animData) {
        ManaProvider provider = ResourceProviderResolver.resolveActiveManaProvider(player);
        if (provider == null) return;
        float reservedFraction = provider.getReservedMana();
        if (reservedFraction <= 0.0f) return;

        int reservedHeight = (int) (barRect.height() * (reservedFraction / (1.0f + reservedFraction)));
        if (reservedHeight <= 0) return;

        int tint = (Math.max(0, Math.min(255, (int) (currentAlpha() * 255.0f))) << 24) | RESERVED_MANA_COLOR;
        blitTinted(graphics, BAR_ID, barRect.x(), barRect.y(), 0, animOffset,
                barRect.width(), reservedHeight, animData.textureWidth, animData.textureHeight, tint);
    }
}
