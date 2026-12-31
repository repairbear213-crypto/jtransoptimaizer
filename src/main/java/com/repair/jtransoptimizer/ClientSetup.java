package com.repair.jtransoptimizer;

import com.repair.jtransoptimizer.core.CacheCleaner;
import com.repair.jtransoptimizer.core.PackCache;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.bus.api.IEventBus;

/** client_side 専用。 */
final class ClientSetup {
    static void register(IEventBus bus) {
        bus.addListener(ClientSetup::onRegisterReloadListeners);
        bus.addListener(ClientSetup::onLoadComplete);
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
