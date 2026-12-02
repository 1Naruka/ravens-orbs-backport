package dev.ravens.hotbar_addon.client.anim;

import dev.ravens.hotbar_addon.RavensHotbarAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashMap;
import java.util.Map;

public final class AnimationMetadataCache {

    private static final Map<ResourceLocation, AnimationMetadata.AnimationData> ANIMATION_CACHE = new HashMap<>();
    private static final Map<ResourceLocation, AnimationMetadata.ScalingInfo> SCALING_CACHE = new HashMap<>();
    private static final Map<ResourceLocation, AnimationMetadata.TextureDimensions> DIMENSIONS_CACHE = new HashMap<>();

    private AnimationMetadataCache() {}

    public static void clear() {
        ANIMATION_CACHE.clear();
        SCALING_CACHE.clear();
        DIMENSIONS_CACHE.clear();
    }

    public static AnimationMetadata.AnimationData getHealthBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/health_bar.png"));
    }

    public static AnimationMetadata.AnimationData getAbsorptionBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/absorption_bar.png"));
    }

    public static AnimationMetadata.AnimationData getExtraStaminaBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/extra_stamina_bar.png"));
    }

    public static AnimationMetadata.AnimationData getStaminaBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/stamina_bar.png"));
    }

    public static AnimationMetadata.AnimationData getManaBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/mana_bar.png"));
    }

    public static AnimationMetadata.AnimationData getAirBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/air_bar.png"));
    }

    public static AnimationMetadata.AnimationData getArmorBarAnimation() {
        return getOrLoadAnimation(RavensHotbarAddon.loc("textures/gui/armor_bar.png"));
    }

    public static AnimationMetadata.AnimationData getOrLoadAnimation(ResourceLocation location) {
        AnimationMetadata.AnimationData cached = ANIMATION_CACHE.get(location);
        if (cached != null) return cached;
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        AnimationMetadata.AnimationData loaded = AnimationMetadata.loadAnimationData(manager, location);
        ANIMATION_CACHE.put(location, loaded);
        return loaded;
    }

    public static AnimationMetadata.ScalingInfo getScalingOrLoad(ResourceLocation location,
                                                                 AnimationMetadata.TextureType textureType) {
        AnimationMetadata.ScalingInfo cached = SCALING_CACHE.get(location);
        if (cached != null) return cached;
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        AnimationMetadata.ScalingInfo loaded = AnimationMetadata.loadScalingInfo(manager, location, textureType);
        SCALING_CACHE.put(location, loaded);
        return loaded;
    }

    public static AnimationMetadata.TextureDimensions getTextureDimensions(ResourceLocation location) {
        AnimationMetadata.TextureDimensions cached = DIMENSIONS_CACHE.get(location);
        if (cached != null) return cached;
        ResourceManager manager = Minecraft.getInstance().getResourceManager();
        AnimationMetadata.TextureDimensions loaded = AnimationMetadata.loadTextureDimensions(manager, location);
        DIMENSIONS_CACHE.put(location, loaded);
        return loaded;
    }
}
