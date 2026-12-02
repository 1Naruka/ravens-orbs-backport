package dev.ravens.hotbar_addon;

import dev.ravens.hotbar_addon.client.ClientInit;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.IExtensionPoint;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.network.NetworkConstants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

@Mod(RavensHotbarAddon.MOD_ID)
public final class RavensHotbarAddon {

    public static final String MOD_ID = "ravens_hotbar_addon";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    public RavensHotbarAddon() {
        ModLoadingContext ctx = ModLoadingContext.get();
        ctx.registerExtensionPoint(
                IExtensionPoint.DisplayTest.class,
                () -> new IExtensionPoint.DisplayTest(() -> NetworkConstants.IGNORESERVERONLY, (remote, isServer) -> true)
        );
        ctx.registerConfig(ModConfig.Type.CLIENT, AddonConfig.SPEC);
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientInit::register);
    }

    public static ResourceLocation loc(String path) {
        return new ResourceLocation(MOD_ID, path);
    }
}
