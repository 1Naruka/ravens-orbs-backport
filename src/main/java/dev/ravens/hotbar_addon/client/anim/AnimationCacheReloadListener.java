package dev.ravens.hotbar_addon.client.anim;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

public final class AnimationCacheReloadListener extends SimplePreparableReloadListener<Void> {

    @Override
    protected Void prepare(ResourceManager manager, ProfilerFiller profiler) {
        return null;
    }

    @Override
    protected void apply(Void preparations, ResourceManager manager, ProfilerFiller profiler) {
        AnimationMetadataCache.clear();
        AnimatedTextureRegistrar.registerAnimatedBarTextures(manager);
    }
}
