package com.repair.jtransoptimizer;

import com.repair.jtransoptimizer.core.Platform;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = JTransOptimizer.MOD_ID, dist = Dist.CLIENT)
public final class JTransOptimizer {
    public static final String MOD_ID = "jtransoptimizer";

    public JTransOptimizer(IEventBus bus) {
        if (Platform.isSupported()) {
            ClientSetup.register(bus);
        }
    }
}
