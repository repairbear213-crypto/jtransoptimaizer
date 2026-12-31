package com.repair.jtransoptimizer.core;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 直接置換ルールのメモリを減らす。
 * 呼び出し元のクラスが存在しないルールは本体で一度も選ばれないため、外しても結果は変わらない。
 */
public final class RuleCompactor {
    private static final ReachableScopes SCOPES = ReachableScopes.ofGame();

    /** com.jtrans.hc2.HcEngine の Dictionary を、読み込み直後に書き換える。 */
    public static void compactHc(Object dictionary) {
        if (dictionary == null) return;
        try {
            compact(dictionary, SCOPES);
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("置換ルールを整理できませんでした", e);
        }
    }

    @SuppressWarnings("unchecked")
    static void compact(Object dictionary, ReachableScopes scopes) throws ReflectiveOperationException {
        Class<?> type = dictionary.getClass();
        Field exactField = Reflect.field(type, "exact");
        Field regexField = Reflect.field(type, "regex");
        Field rulesField = Reflect.field(type, "rules");
        Field mixedScopesField = Reflect.field(type, "mixedScopes");
        Field mixedRenderField = Reflect.field(type, "mixedRenderRules");
        List<Object> rules = (List<Object>) rulesField.get(dictionary);
        if (rules.isEmpty()) return;

        Class<?> rule = rules.get(0).getClass();
        Field kind = Reflect.field(rule, "scopeKind");
        Field scope = Reflect.field(rule, "scope");
        Field order = Reflect.field(rule, "order");
        Field[] strings = {scope, Reflect.field(rule, "target"), Reflect.field(rule, "req"),
                Reflect.field(rule, "owner")};

        // 先にすべて組み立ててから差し替える(途中で失敗しても元のまま)
        Map<String, String> pool = new HashMap<>();
        List<Object> kept = new ArrayList<>(rules.size());
        for (Object item : rules) {
            int scopeKind = kind.getInt(item);
            if (scopeKind == 0 || scopes.contains((String) scope.get(item), scopeKind == 1)) kept.add(item);
        }
        java.util.Set<Object> alive = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        alive.addAll(kept);

        Map<String, List<Object>> oldExact = (Map<String, List<Object>>) exactField.get(dictionary);
        Map<String, List<Object>> exact = new HashMap<>(oldExact.size() * 4 / 3 + 1);
        oldExact.forEach((source, list) -> {
            List<Object> left = filter(list, alive::contains);
            if (!left.isEmpty()) exact.put(source, List.copyOf(left));
        });
        List<Object> regex = List.copyOf(filter((List<Object>) regexField.get(dictionary), alive::contains));
        List<Object> mixedRender =
                List.copyOf(filter((List<Object>) mixedRenderField.get(dictionary), alive::contains));
        Set<String> mixedScopes = Set.copyOf(filter((Set<String>) mixedScopesField.get(dictionary),
                name -> scopes.contains(name, true)));

        for (int i = 0; i < kept.size(); i++) {
            Object item = kept.get(i);
            order.setInt(item, i);
            for (Field field : strings) {
                String value = (String) field.get(item);
                if (value != null) field.set(item, pool.computeIfAbsent(value, key -> key));
            }
        }
        int removed = rules.size() - kept.size();
        exactField.set(dictionary, java.util.Collections.unmodifiableMap(exact));
        regexField.set(dictionary, regex);
        rulesField.set(dictionary, List.copyOf(kept));
        mixedScopesField.set(dictionary, mixedScopes);
        mixedRenderField.set(dictionary, mixedRender);
        Log.info("直接置換ルール: " + rules.size() + " 件中、使われない " + removed + " 件を外しました");
    }

    private static <T> List<T> filter(Collection<T> source, Predicate<? super T> keep) {
        List<T> result = new ArrayList<>();
        for (T item : source) if (keep.test(item)) result.add(item);
        return result;
    }

    /** com.jtrans.HardcodedTextTranslations の呼び出し元つきルールを整理する。 */
    public static void compactLegacy(Map<String, List<?>> scoped, List<?> scopedRegex) {
        try {
            for (var iterator = scoped.values().iterator(); iterator.hasNext(); ) {
                List<?> list = iterator.next();
                list.removeIf(item -> !reachable(item));
                if (list.isEmpty()) iterator.remove();
            }
            scopedRegex.removeIf(item -> !reachable(item));
        } catch (RuntimeException e) {
            Log.warn("旧方式の置換ルールを整理できませんでした", e);
        }
    }

    private static boolean reachable(Object item) {
        try {
            String scope = (String) Reflect.field(item.getClass(), "scope").get(item);
            boolean exactClass = Reflect.field(item.getClass(), "exactClass").getBoolean(item);
            return SCOPES.contains(scope, exactClass);
        } catch (ReflectiveOperationException e) {
            return true;
        }
    }

    private RuleCompactor() {
    }
}
