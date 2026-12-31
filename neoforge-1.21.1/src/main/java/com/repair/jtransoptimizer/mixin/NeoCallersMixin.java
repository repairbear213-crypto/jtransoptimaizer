package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.core.CallerCheck;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** NeoForge は JavaScript の coremod が使えないため、呼び出し側を差し替える。 */
@Pseudo
@Mixin(targets = "com.jtrans.hc2.HcEngine", remap = false)
public abstract class NeoCallersMixin {
    @Redirect(method = {"apply", "resolve", "reqOk"}, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/jtrans/control/TranslationControl;allowCallers(Ljava/lang/Iterable;)Z"),
            require = 0, remap = false)
    private static boolean jtransoptimizer$fastCallers(Iterable<String> names) {
        return CallerCheck.allowCallers(names);
    }
}
