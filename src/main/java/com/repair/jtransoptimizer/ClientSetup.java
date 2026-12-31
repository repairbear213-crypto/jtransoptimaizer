package com.repair.jtransoptimizer;

import com.repair.jtransoptimizer.core.CacheCleaner;
import com.repair.jtransoptimizer.core.PackCache;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraftforge.client.event.RegisterClientReloadListenersEvent;
import net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** client_side 専用。 */
final class ClientSetup {
    static void register() {
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientSetup::onRegisterReloadListeners);
        FMLJavaModLoadingContext.get().getModEventBus().addListener(ClientSetup::onLoadComplete);
    }

    private static void onRegisterReloadListeners(RegisterClientReloadListenersEvent event) {
        event.registerReloadListener(new ReleaseListener());
    }

    private static void onLoadComplete(FMLLoadCompleteEvent event) {
        CacheCleaner.start();
    }

    private static final class ReleaseListener implements ResourceManagerReloadListener {
        @Override
        public void onResourceManagerReload(ResourceManager manager) {
            PackCache.release();
        }
    }
}
