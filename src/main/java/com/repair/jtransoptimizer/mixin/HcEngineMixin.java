package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.core.HcPrefilter;
import com.repair.jtransoptimizer.core.RuleCompactor;
import com.repair.jtransoptimizer.core.Platform;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.jtrans.hc2.HcEngine", remap = false)
public abstract class HcEngineMixin {
    @Inject(method = "apply(Ljava/lang/String;I)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skip(String text, int stage, CallbackInfoReturnable<String> cir) {
        if (HcPrefilter.isUntranslatable(text, stage)) {
            cir.setReturnValue(text);
        }
    }

    /** 統合サーバー側で作る文章は置き換えない(保存データに日本語が混ざるのを防ぐ)。 */
    @Inject(method = "literal(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skipServer(String text, CallbackInfoReturnable<String> cir) {
        if (Platform.isServerThread()) {
            cir.setReturnValue(text);
        }
    }

    @Inject(method = "load", at = @At("RETURN"), require = 0, remap = false)
    private static void jtransoptimizer$compact(CallbackInfoReturnable<Object> cir) {
        RuleCompactor.compactHc(cir.getReturnValue());
    }
}
