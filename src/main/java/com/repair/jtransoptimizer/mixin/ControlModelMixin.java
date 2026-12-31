package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.ClientReload;
import java.util.Set;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 設定画面で保存したら反映し、案内文もそれに合わせる。 */
@Pseudo
@Mixin(targets = "com.jtrans.control.ControlModel", remap = false)
public abstract class ControlModelMixin {
    @Shadow public String message;
    @Shadow @Final public Set<String> disabled;

    @Shadow public abstract boolean dirty();

    @Inject(method = "<init>", at = @At("RETURN"), require = 0, remap = false)
    private void jtransoptimizer$initialMessage(CallbackInfo ci) {
        message = "保存するとすぐに反映されます";
    }

    @Inject(method = {"toggle", "setAll"}, at = @At("RETURN"), require = 0, remap = false)
    private void jtransoptimizer$editMessage(CallbackInfo ci) {
        message = dirty() ? "未保存です。保存すると反映されます" : "保存済みです";
    }

    @Inject(method = "save()V", at = @At("RETURN"), require = 0, remap = false)
    private void jtransoptimizer$applyNow(CallbackInfo ci) {
        message = ClientReload.apply(disabled);
    }
}
