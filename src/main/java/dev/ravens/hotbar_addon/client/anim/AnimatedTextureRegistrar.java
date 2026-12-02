package dev.ravens.hotbar_addon.client.anim;

import dev.ravens.hotbar_addon.RavensHotbarAddon;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.SimpleTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.metadata.animation.AnimationMetadataSection;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public final class AnimatedTextureRegistrar {

    // Subclass prevents GeckoLib/AzureLib from replacing vertical strip textures.
    private static final class BarStripTexture extends SimpleTexture {
        BarStripTexture(ResourceLocation location) {
            super(location);
        }
    }

    private static final Set<ResourceLocation> REGISTERED = new HashSet<>();

    private AnimatedTextureRegistrar() {}

    public static void registerAnimatedBarTextures(ResourceManager resourceManager) {
        TextureManager textureManager = Minecraft.getInstance().getTextureManager();
        if (textureManager == null) return;

        Map<ResourceLocation, Resource> textures = resourceManager.listResources("textures/gui",
                id -> id.getNamespace().equals(RavensHotbarAddon.MOD_ID) && id.getPath().endsWith(".png"));

        for (Map.Entry<ResourceLocation, Resource> entry : textures.entrySet()) {
            ResourceLocation id = entry.getKey();
            if (REGISTERED.contains(id)) continue;
            if (!hasAnimationMetadata(id, entry.getValue())) continue;
            textureManager.register(id, new BarStripTexture(id));
            REGISTERED.add(id);
        }
    }

    private static boolean hasAnimationMetadata(ResourceLocation id, Resource resource) {
        try {
            return resource.metadata().getSection(AnimationMetadataSection.SERIALIZER).isPresent();
        } catch (Exception e) {
            RavensHotbarAddon.LOGGER.warn("Skipping unreadable texture metadata for {}", id, e);
            return false;
        }
    }
}
