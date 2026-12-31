package com.repair.jtransoptimizer;

import com.repair.jtransoptimizer.core.Platform;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod(JTransOptimizer.MOD_ID)
public final class JTransOptimizer {
    public static final String MOD_ID = "jtransoptimizer";

    public JTransOptimizer() {
        if (Platform.isSupported()) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientSetup::register);
        }
    }
}
