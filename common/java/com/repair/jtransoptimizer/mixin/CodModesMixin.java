package com.repair.jtransoptimizer.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** キリル文字がない文字列は本体でも訳されないので、呼び出し元の判定より先に戻る。 */
@Pseudo
@Mixin(targets = "com.jtrans.codmodes.CodModesText", remap = false)
public abstract class CodModesMixin {
    @Inject(method = "translateForDisplay(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skip(String text, CallbackInfoReturnable<String> cir) {
        if (text == null || text.codePoints().noneMatch(
                c -> Character.UnicodeScript.of(c) == Character.UnicodeScript.CYRILLIC)) {
            cir.setReturnValue(text);
        }
    }
}
