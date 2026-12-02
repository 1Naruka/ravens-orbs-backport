package dev.ravens.hotbar_addon.client.orb;

import dev.ravens.hotbar_addon.OrbType;
import dev.ravens.hotbar_addon.RavensHotbarAddon;
import dev.ravens.hotbar_addon.client.BaseModBridge;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadata;
import dev.ravens.hotbar_addon.client.anim.AnimationMetadataCache;
import dev.ravens.hotbar_addon.client.anim.NineSliceRenderer;
import dev.ravens.hotbar_addon.client.anim.OrbRenderUtil;
import dev.ravens.hotbar_addon.client.anim.OrbTickHandler;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;

public final class ArmorOrbRenderer extends AbstractOrbRenderer {

    public static final ArmorOrbRenderer INSTANCE = new ArmorOrbRenderer();

    private static final int MAX_EXPECTED_ARMOR = 20;
    private static final int MAX_EXPECTED_PROT = 16;

    private static final OrbConfig CONFIG = new OrbConfig(
            80, 10, 0, 0,
            74, 4, 3, 3,
            80, 10, 0, -3,
            20, 3, 40, 4, 0.5f,
            0xFFFFFF, 200, OrbConfig.HorizontalAlignment.CENTER,
            36, 27,
            OrbConfig.AnchorPlacement.ARMOR,
            true, false,
            OrbConfig.BarVisibility.SMART_FADE,
            OrbConfig.FillDirection.HORIZONTAL,
            OrbConfig.TextBehavior.NEVER
    );

    private static final ResourceLocation BACKGROUND_ID = RavensHotbarAddon.loc("textures/gui/armor_background.png");
    private static final ResourceLocation FOREGROUND_ID = RavensHotbarAddon.loc("textures/gui/armor_foreground.png");
    private static final ResourceLocation BAR_ID = RavensHotbarAddon.loc("textures/gui/armor_bar.png");
    private static final ResourceLocation PROTECTION_OVERLAY = RavensHotbarAddon.loc("textures/gui/protection_overlay.png");

    private static final ResourceLocation[] TIER_ICONS = new ResourceLocation[11];

    static {
        for (int i = 0; i < TIER_ICONS.length; i++) {
            TIER_ICONS[i] = RavensHotbarAddon.loc("textures/gui/armors/tier_" + i + ".png");
        }
    }

    private ArmorOrbRenderer() {}

    public static boolean shouldSuppressVanillaArmor() {
        String behavior = BaseModBridge.getArmorBehaviorName();
        return !"VANILLA".equals(behavior);
    }

    public static boolean isCustomArmorEnabled() {
        String behavior = BaseModBridge.getArmorBehaviorName();
        return "CUSTOM".equals(behavior);
    }

    @Override
    public OrbType orbType() {
        return OrbType.ARMOR;
    }

    @Override
    protected OrbConfig config() {
        return CONFIG;
    }

    @Override
    protected ResourceLocation previewBarTexture() {
        return BAR_ID;
    }

    @Override
    protected void renderPreviewExtras(GuiGraphics graphics, OrbConfig.ScreenRect complexRect, OrbConfig.ScreenRect barRect) {
        blitTinted(graphics, TIER_ICONS[7], complexRect.x(), complexRect.y() - 4,
                0, 0, 16, 16, 16, 16, 0xFFFFFFFF);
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
        return AnimationMetadataCache.getArmorBarAnimation();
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
        return super.shouldRender(player) && isCustomArmorEnabled();
    }

    @Override
    protected float currentValue(Player player) {
        return player.getArmorValue();
    }

    @Override
    protected float maxValue(Player player) {
        return MAX_EXPECTED_ARMOR;
    }

    @Override
    protected boolean smartFadeTrigger(Player player, float current, float max) {
        return player.getArmorValue() <= 0;
    }

    @Override
    protected void renderBarOverlays(GuiGraphics graphics, Player player,
                                     float current, float max, OrbConfig.ScreenRect barRect, float alpha) {
        int totalProtection = totalProtectionLevel(player);
        if (totalProtection > 0) {
            float protRatio = Math.min(1.0f, (float) totalProtection / MAX_EXPECTED_PROT);
            float pulse = 0.5f + (OrbTickHandler.getOverlayFlashAlpha() * 0.5f);
            int iconReserve = 8;
            int adjustedW = barRect.width() - iconReserve;
            int overlayW = (int) (adjustedW * protRatio);
            if (overlayW > 0) {
                AnimationMetadata.TextureDimensions dims = AnimationMetadataCache.getTextureDimensions(PROTECTION_OVERLAY);
                NineSliceRenderer.renderWithScaling(graphics, PROTECTION_OVERLAY,
                        AnimationMetadataCache.getScalingOrLoad(PROTECTION_OVERLAY, AnimationMetadata.TextureType.OVERLAY_ANIMATED),
                        barRect.x() + iconReserve, barRect.y(), overlayW, barRect.height(),
                        dims.width, dims.height, OrbRenderUtil.whiteWithAlpha(pulse * alpha));
            }
        }

        int tier = armorTier((int) current);
        OrbConfig.ScreenRect complex = getComplexRect(CONFIG);
        blitTinted(graphics, TIER_ICONS[tier], complex.x(), complex.y() - 4,
                0, 0, 16, 16, 16, 16, OrbRenderUtil.whiteWithAlpha(alpha));
    }

    private static int armorTier(int armorValue) {
        if (armorValue <= 0) return 0;
        int tier = (int) ((float) armorValue / MAX_EXPECTED_ARMOR * 10.0f);
        return Math.max(1, Math.min(10, tier));
    }

    private static int totalProtectionLevel(Player player) {
        int total = 0;
        for (ItemStack armorPiece : player.getArmorSlots()) {
            total += EnchantmentHelper.getItemEnchantmentLevel(Enchantments.ALL_DAMAGE_PROTECTION, armorPiece);
        }
        return total;
    }
}
