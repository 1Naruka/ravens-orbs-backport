package dev.ravens.hotbar_addon.client.orb;

import dev.ravens.hotbar_addon.AddonConfig;
import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.BaseModBridge;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;

public final class AirOrbRenderer extends AbstractOrbRenderer {

    public static final AirOrbRenderer INSTANCE = new AirOrbRenderer();

    private static final float CRITICAL_RATIO = 0.2f;

    private static final OrbConfig CONFIG_ALWAYS = buildConfig(OrbConfig.BarVisibility.ALWAYS);
    private static final OrbConfig CONFIG_SMART_FADE = buildConfig(OrbConfig.BarVisibility.SMART_FADE);

    private static final ResourceLocation BACKGROUND_ID = RavensHotbarAddon.loc("textures/gui/air_background.png");
    private static final ResourceLocation FOREGROUND_ID = RavensHotbarAddon.loc("textures/gui/air_foreground.png");
    private static final ResourceLocation AIR_BAR = RavensHotbarAddon.loc("textures/gui/air_bar.png");
    private static final ResourceLocation AIR_BAR_CRITICAL = RavensHotbarAddon.loc("textures/gui/air_bar_critical.png");

    private AirOrbRenderer() {}

    private static OrbConfig buildConfig(OrbConfig.BarVisibility visibility) {
        return new OrbConfig(
                39, 48, 0, 0,
                23, 30, 7, 14,
                39, 48, 0, 0,
                7, 14, 23, 30, 0.5f,
                0xFFFFFF, 200, OrbConfig.HorizontalAlignment.CENTER,
                -20, -28,
                OrbConfig.AnchorPlacement.HUNGER,
                true, true,
                visibility,
                OrbConfig.FillDirection.VERTICAL,
                OrbConfig.TextBehavior.NEVER
        );
    }

    public static boolean shouldSuppressVanillaAir() {
        String behavior = BaseModBridge.getAirBehaviorName();
        return !"VANILLA".equals(behavior);
    }

    public static boolean isCustomAirEnabled() {
        String behavior = BaseModBridge.getAirBehaviorName();
        return !"VANILLA".equals(behavior) && !"HIDDEN".equals(behavior);
    }

    @Override
    public OrbType orbType() {
        return OrbType.AIR;
    }

    @Override
    protected OrbConfig config() {
        return AddonConfig.alwaysShowAirOrb() ? CONFIG_ALWAYS : CONFIG_SMART_FADE;
    }

    @Override
    protected ResourceLocation previewBarTexture() {
        return AIR_BAR;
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
        float ratio = max <= 0.0f ? 0.0f : current / max;
        return ratio <= CRITICAL_RATIO ? AIR_BAR_CRITICAL : AIR_BAR;
    }

    @Override
    protected AnimationMetadata.AnimationData barAnimation() {
        return AnimationMetadataCache.getAirBarAnimation();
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
        return super.shouldRender(player) && isCustomAirEnabled();
    }

    @Override
    protected float currentValue(Player player) {
        return player.getAirSupply();
    }

    @Override
    protected float maxValue(Player player) {
        return player.getMaxAirSupply();
    }

    @Override
    protected boolean shouldFadeWhenFull(Player player, float current, float max) {
        if (AddonConfig.alwaysShowAirOrb()) {
            return false;
        }
        return smartFadeTrigger(player, current, max);
    }

    @Override
    protected boolean smartFadeTrigger(Player player, float current, float max) {
        return !player.isUnderWater() && current >= max;
    }
}
