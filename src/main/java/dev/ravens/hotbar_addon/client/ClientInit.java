package dev.ravens.hotbar_addon.client;

import dev.ravens.hotbar_addon.client.anim.AnimationCacheReloadListener;
import dev.ravens.hotbar_addon.client.anim.OrbTickHandler;
import dev.ravens.hotbar_addon.client.config.AddonConfigScreen;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

public final class ClientInit {

    private ClientInit() {}

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(
                ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new AddonConfigScreen(parent))
        );

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(HudEventHandler::onRegisterOverlays);
        modBus.addListener(ClientInit::onRegisterReloadListeners);

        MinecraftForge.EVENT_BUS.register(HudEventHandler.class);
        MinecraftForge.EVENT_BUS.register(OrbTickHandler.class);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new AnimationCacheReloadListener());
    }
}
