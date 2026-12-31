package com.repair.jtransoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** MCA Quests がなければ何もしない。 */
@Pseudo
@Mixin(targets = "com.jtrans.mcaquests.McaQuestsHardcodedTranslations", remap = false)
public abstract class McaQuestsMixin {
    @Shadow
    private static boolean hasMod() {
        throw new AssertionError();
    }

    @Inject(method = "translateLiteral(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skip(String text, CallbackInfoReturnable<String> cir) {
        if (!hasMod()) {
            cir.setReturnValue(text);
        }
    }
}
