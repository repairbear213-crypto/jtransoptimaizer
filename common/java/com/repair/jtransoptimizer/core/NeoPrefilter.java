package com.repair.jtransoptimizer.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** NeoForge 1.21.1 の直接置換用。考え方は {@link LegacyPrefilter} と同じ。 */
public final class NeoPrefilter {
    private final Map<?, ?> exact;
    private final Rule[] rules;
    private final BoundedCache cache = new BoundedCache();

    /** 必要な固定文字列がない文字列には、正規表現を実行しない。 */
    private record Rule(Pattern pattern, String literal) {
    }

    public NeoPrefilter(Map<?, ?> exact, List<Object[]> regex) {
        this.exact = exact;
        List<Rule> list = new ArrayList<>();
        synchronized (regex) {
            for (Object[] rule : regex) {
                Pattern pattern = (Pattern) rule[1];
                list.add(new Rule(pattern, RequiredLiteral.of(pattern).part()));
            }
        }
        this.rules = list.toArray(new Rule[0]);
    }

    /** true なら本体の処理結果は必ず原文になる。 */
    public boolean isUntranslatable(String text) {
        if (text == null || text.isEmpty()) return false;
        Boolean cached = cache.get(text);
        if (cached != null) return cached;
        boolean result = !eligible(text) || !hasCandidate(text);
        cache.put(text, result);
        return result;
    }

    private boolean hasCandidate(String text) {
        if (exact.containsKey(text)) return true;
        for (Rule rule : rules) {
            if (text.contains(rule.literal) && rule.pattern.matcher(text).matches()) return true;
        }
        return false;
    }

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
