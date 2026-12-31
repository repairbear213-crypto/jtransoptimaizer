package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.core.CallerCheck;
import com.repair.jtransoptimizer.core.NeoPrefilter;
import com.repair.jtransoptimizer.core.Platform;
import java.util.List;
import java.util.Map;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.jtrans.neoforge1211.NeoForgeHardcodedTranslations", remap = false)
public abstract class NeoHardcodedMixin {
    @Shadow @Final private static Map<String, List<String[]>> EXACT;
    @Shadow @Final private static List<Object[]> REGEX;

    @Unique private static volatile NeoPrefilter jtransoptimizer$prefilter;

    @Unique
    private static boolean jtransoptimizer$skip(String text) {
        NeoPrefilter prefilter = jtransoptimizer$prefilter;
        if (prefilter == null) {
            jtransoptimizer$prefilter = prefilter = new NeoPrefilter(EXACT, REGEX);
        }
        return prefilter.isUntranslatable(text);
    }

    @Inject(method = "translate(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skipRender(String text, CallbackInfoReturnable<String> cir) {
        if (jtransoptimizer$skip(text)) {
            cir.setReturnValue(text);
        }
    }

    @Inject(method = "translateLiteral(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skipLiteral(String text, CallbackInfoReturnable<String> cir) {
        if (Platform.isServerThread() || jtransoptimizer$skip(text)) {
            cir.setReturnValue(text);
        }
    }

    @Redirect(method = {
            "translate(Ljava/lang/String;)Ljava/lang/String;",
            "translateLiteral(Ljava/lang/String;)Ljava/lang/String;"
    }, at = @At(value = "INVOKE", remap = false,
            target = "Lcom/jtrans/control/TranslationControl;shouldTranslate(Ljava/lang/String;Ljava/lang/String;)Z"),
            require = 0, remap = false)
    private static boolean jtransoptimizer$fastCheck(String text, String owner) {
        return CallerCheck.shouldTranslate(text, owner);
    }

    /** 直前の translate で同じ呼び出し元を確認済みのため省略する。 */
    @Redirect(method = "isJapaneseSelected()Z", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/jtrans/control/TranslationControl;shouldTranslate(Ljava/lang/String;Ljava/lang/String;)Z"),
            require = 0, remap = false)
    private static boolean jtransoptimizer$skipDuplicateCheck(String text, String owner) {
        return true;
    }
}
