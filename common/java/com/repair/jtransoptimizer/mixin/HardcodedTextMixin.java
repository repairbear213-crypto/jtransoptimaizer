package com.repair.jtransoptimizer.mixin;

import com.repair.jtransoptimizer.core.LegacyPrefilter;
import com.repair.jtransoptimizer.core.RuleCompactor;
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
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "com.jtrans.HardcodedTextTranslations", remap = false)
public abstract class HardcodedTextMixin {
    @Shadow @Final private static Map<String, String> LITERAL_SAFE;
    @Shadow @Final private static Map<String, List<?>> SCOPED;
    @Shadow @Final private static List<?> RENDER_REGEX;
    @Shadow @Final private static List<?> LITERAL_REGEX;
    @Shadow @Final private static List<?> SCOPED_REGEX;

    @Unique private static volatile boolean jtransoptimizer$initialized;
    @Unique private static volatile LegacyPrefilter jtransoptimizer$prefilter;

    @Inject(method = "<clinit>", at = @At("RETURN"), require = 0, remap = false)
    private static void jtransoptimizer$compact(CallbackInfo ci) {
        RuleCompactor.compactLegacy(SCOPED, SCOPED_REGEX);
    }

    @Unique
    private static boolean jtransoptimizer$skip(String text, boolean literal) {
        if (!jtransoptimizer$initialized) {
            jtransoptimizer$prefilter = LegacyPrefilter.create(
                    LITERAL_SAFE, SCOPED, SCOPED_REGEX, RENDER_REGEX, LITERAL_REGEX);
            jtransoptimizer$initialized = true;
        }
        LegacyPrefilter prefilter = jtransoptimizer$prefilter;
        return prefilter != null && prefilter.isUntranslatable(text, literal);
    }

    @Inject(method = "translate(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skipRender(String text, CallbackInfoReturnable<String> cir) {
        if (jtransoptimizer$skip(text, false)) {
            cir.setReturnValue(text);
        }
    }

    @Inject(method = "translateLiteral(Ljava/lang/String;)Ljava/lang/String;", at = @At("HEAD"),
            cancellable = true, require = 0, remap = false)
    private static void jtransoptimizer$skipLiteral(String text, CallbackInfoReturnable<String> cir) {
        if (Platform.isServerThread() || jtransoptimizer$skip(text, true)) {
            cir.setReturnValue(text);
        }
    }

    /** 直前の translate / translateLiteral で同じ呼び出し元を確認済みのため省略する。 */
    @Redirect(method = "isJapaneseSelected()Z", at = @At(value = "INVOKE", remap = false,
            target = "Lcom/jtrans/control/TranslationControl;shouldTranslate(Ljava/lang/String;Ljava/lang/String;)Z"),
            require = 0, remap = false)
    private static boolean jtransoptimizer$skipDuplicateCheck(String text, String owner) {
        return true;
    }
}
