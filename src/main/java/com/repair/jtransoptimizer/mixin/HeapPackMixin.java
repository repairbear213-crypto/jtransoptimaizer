package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.client.DirectPack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.jtrans.universal.HeapFilteredForge1211Pack", remap = false)
public abstract class HeapPackMixin {
    @Inject(method = "tryRegister", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$direct(Object event, CallbackInfoReturnable<Boolean> cir) {
        if (DirectPack.register(event)) {
            cir.setReturnValue(true);
        }
    }
}
