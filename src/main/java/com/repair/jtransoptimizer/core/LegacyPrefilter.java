package com.repair.jtransoptimizer.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * com.jtrans.HardcodedTextTranslations 用。
 * どのルールにも当たらない文字列は、呼び出し元を調べるまでもなく原文のままになる。
 * ルールの呼び出し元条件は無視して判定するので、省略しすぎることはない。
 */
public final class LegacyPrefilter {
    private final Map<?, ?> literalSafe;
    private final Map<?, ?> scoped;
    private final Rule[] renderRules;
    private final Rule[] literalRules;
    private final BoundedCache renderCache = new BoundedCache();
    private final BoundedCache literalCache = new BoundedCache();

    private record Rule(Pattern pattern, String hint) {
        boolean matches(String text) {
            return (hint.isEmpty() || text.contains(hint)) && pattern.matcher(text).matches();
        }
    }

    private LegacyPrefilter(Map<?, ?> literalSafe, Map<?, ?> scoped, Rule[] renderRules, Rule[] literalRules) {
        this.literalSafe = literalSafe;
        this.scoped = scoped;
        this.renderRules = renderRules;
        this.literalRules = literalRules;
    }

    /** 失敗した場合は null を返し、本体の処理をそのまま使う。 */
    public static LegacyPrefilter create(Map<?, ?> literalSafe, Map<?, ?> scoped, List<?> scopedRegex,
                                         List<?> renderRegex, List<?> literalRegex) {
        try {
            return new LegacyPrefilter(literalSafe, scoped,
                    rules(scopedRegex, renderRegex), rules(scopedRegex, literalRegex));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("JTrans の置換ルールを読み取れないため、最適化を行いません", e);
            return null;
        }
    }

    private static Rule[] rules(List<?> first, List<?> second) throws ReflectiveOperationException {
        List<Object> all = new ArrayList<>(first);
        all.addAll(second);
        Rule[] result = new Rule[all.size()];
        for (int i = 0; i < result.length; i++) {
            Object rule = all.get(i);
            Class<?> type = rule.getClass();
            while (!type.getSimpleName().equals("RegexRule")) {
                type = type.getSuperclass();
                if (type == null) throw new NoSuchFieldException("RegexRule");
            }
            result[i] = new Rule((Pattern) Reflect.field(type, "pattern").get(rule),
                    (String) Reflect.field(type, "hint").get(rule));
        }
        return result;
    }

    /** true なら本体の処理結果は必ず原文になる。 */
    public boolean isUntranslatable(String text, boolean literal) {
        if (text == null || text.isEmpty()) return false;
        BoundedCache cache = literal ? literalCache : renderCache;
        Boolean cached = cache.get(text);
        if (cached != null) return cached;
        boolean result = !eligible(text) || !hasCandidate(text, literal);
        cache.put(text, result);
        return result;
    }

    private boolean hasCandidate(String text, boolean literal) {
        if (scoped.containsKey(text) || literal && literalSafe.containsKey(text)) return true;
        for (Rule rule : literal ? literalRules : renderRules) {
            if (rule.matches(text)) return true;
        }
        return false;
    }

    /** 本体の eligible と同じ条件(日本語を含まず、英字を含む)。 */
    private static boolean eligible(String text) {
        boolean ascii = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u3040' && c <= '\u30ff' || c >= '\u3400' && c <= '\u9fff') return false;
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z') ascii = true;
        }
        return ascii;
    }
}
