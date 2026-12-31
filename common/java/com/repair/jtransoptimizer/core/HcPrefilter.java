package com.repair.jtransoptimizer.core;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/** com.jtrans.hc2.HcEngine 用。考え方は {@link LegacyPrefilter} と同じ。 */
public final class HcPrefilter {
    private static final MethodHandle CURRENT;
    private static final MethodHandle JAPANESE;
    private static final MethodHandle DICTIONARY;
    private static final MethodHandle EXACT;
    private static final MethodHandle REGEX;
    private static final MethodHandle PATTERN;
    private static final MethodHandle STAGES;
    private static final MethodHandle MIXED;
    private static volatile Snapshot snapshot;
    private static volatile boolean failed;

    static {
        MethodHandle[] handles = new MethodHandle[8];
        try {
            ClassLoader loader = HcPrefilter.class.getClassLoader();
            String engine = "com.jtrans.hc2.HcEngine";
            Class<?> engineClass = Class.forName(engine, false, loader);
            Class<?> state = Class.forName(engine + "$State", false, loader);
            Class<?> dictionary = Class.forName(engine + "$Dictionary", false, loader);
            Class<?> rule = Class.forName(engine + "$Rule", false, loader);
            handles[0] = getter(engineClass, "current", MethodType.methodType(Object.class));
            handles[1] = getter(state, "japanese", MethodType.methodType(boolean.class, Object.class));
            handles[2] = getter(state, "dictionary", MethodType.methodType(Object.class, Object.class));
            handles[3] = getter(dictionary, "exact", MethodType.methodType(Map.class, Object.class));
            handles[4] = getter(dictionary, "regex", MethodType.methodType(List.class, Object.class));
            handles[5] = getter(rule, "pattern", MethodType.methodType(Pattern.class, Object.class));
            handles[6] = getter(rule, "stages", MethodType.methodType(int.class, Object.class));
            handles[7] = getter(rule, "mixed", MethodType.methodType(boolean.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("JTrans hc2 の構造が想定と違うため、この部分の最適化を行いません", e);
            failed = true;
        }
        CURRENT = handles[0];
        JAPANESE = handles[1];
        DICTIONARY = handles[2];
        EXACT = handles[3];
        REGEX = handles[4];
        PATTERN = handles[5];
        STAGES = handles[6];
        MIXED = handles[7];
    }

    private static MethodHandle getter(Class<?> owner, String name, MethodType type)
            throws ReflectiveOperationException {
        return MethodHandles.lookup().unreflectGetter(Reflect.field(owner, name)).asType(type);
    }

    private record Rule(Pattern pattern, boolean mixed, String literal) {
        boolean matches(String text, boolean eligible) {
            return (eligible || mixed) && pattern.matcher(text).matches();
        }
    }

    /** 固定の書き出しを持つルールは先頭の文字ごとに分け、残りは含まれる文字列で絞り込む。 */
    private static final class Index {
        private final Map<Character, Rule[]> byFirstChar = new HashMap<>();
        private final Rule[] others;

        Index(List<Rule> prefixed, List<Rule> others) {
            Map<Character, List<Rule>> groups = new HashMap<>();
            for (Rule rule : prefixed) {
                groups.computeIfAbsent(rule.literal.charAt(0), key -> new ArrayList<>()).add(rule);
            }
            groups.forEach((key, list) -> byFirstChar.put(key, list.toArray(new Rule[0])));
            this.others = others.toArray(new Rule[0]);
        }

        boolean matches(String text, boolean eligible) {
            Rule[] group = byFirstChar.get(text.charAt(0));
            if (group != null) {
                for (Rule rule : group) {
                    if (text.startsWith(rule.literal) && rule.matches(text, eligible)) return true;
                }
            }
            for (Rule rule : others) {
                if (text.contains(rule.literal) && rule.matches(text, eligible)) return true;
            }
            return false;
        }
    }

    private static final class Snapshot {
        final Object dictionary;
        final Map<?, ?> exact;
        /** 添字は本体の stage(1 = 文章の生成時、2 = 描画時)。 */
        final Index[] rules = new Index[3];
        final BoundedCache[] caches = {null, new BoundedCache(), new BoundedCache()};

        Snapshot(Object dictionary) throws Throwable {
            this.dictionary = dictionary;
            this.exact = (Map<?, ?>) EXACT.invokeExact(dictionary);
            List<?> regex = (List<?>) REGEX.invokeExact(dictionary);
            for (int stage = 1; stage <= 2; stage++) {
                List<Rule> prefixed = new ArrayList<>();
                List<Rule> others = new ArrayList<>();
                for (Object rule : regex) {
                    if (((int) STAGES.invokeExact(rule) & stage) == 0) continue;
                    Pattern pattern = (Pattern) PATTERN.invokeExact(rule);
                    boolean mixed = (boolean) MIXED.invokeExact(rule);
                    RequiredLiteral literal = RequiredLiteral.of(pattern);
                    if (literal.prefix().isEmpty()) {
                        others.add(new Rule(pattern, mixed, literal.part()));
                    } else {
                        prefixed.add(new Rule(pattern, mixed, literal.prefix()));
                    }
                }
                rules[stage] = new Index(prefixed, others);
            }
        }

        boolean isUntranslatable(String text, int stage) {
            BoundedCache cache = caches[stage];
            Boolean cached = cache.get(text);
            if (cached != null) return cached;
            boolean result = !exact.containsKey(text) && !rules[stage].matches(text, eligible(text));
            cache.put(text, result);
            return result;
        }
    }

    /** true なら本体の処理結果は必ず原文になる。 */
    public static boolean isUntranslatable(String text, int stage) {
        if (failed || text == null || text.isEmpty() || stage < 1 || stage > 2) return false;
        try {
            Object state = (Object) CURRENT.invokeExact();
            // 日本語以外なら本体がすぐに戻るので何もしない
            if (!(boolean) JAPANESE.invokeExact(state)) return false;
            Object dictionary = (Object) DICTIONARY.invokeExact(state);
            // 辞書の読み込みは本体に任せる
            if (dictionary == null) return false;
            Snapshot local = snapshot;
            if (local == null || local.dictionary != dictionary) {
                snapshot = local = new Snapshot(dictionary);
            }
            return local.isUntranslatable(text, stage);
        } catch (Throwable e) {
            failed = true;
            Log.warn("hc2 の判定に失敗したため、この部分の最適化を停止します", e);
            return false;
        }
    }

    /** 本体の eligible と同じ条件。 */
    private static boolean eligible(String text) {
        boolean letter = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= '\u3040' && c <= '\u30ff' || c >= '\u4e00' && c <= '\u9fff'
                    || c >= '\uff66' && c <= '\uff9f') return false;
            if (Character.isLetter(c)) letter = true;
        }
        return letter;
    }

    private HcPrefilter() {
    }
}
