package com.repair.jtransoptimizer.core;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** MOD ごとの翻訳の有効・無効を、再起動せずに切り替える。 */
public final class LiveControl {
    public enum Result { APPLIED, APPLIED_PARTLY, NEEDS_RESTART }

    /** 設定ファイル上の無効リスト(このクラスが足した別名を含まない)。 */
    private static Set<String> configured;
    private static boolean directPack;

    /** 直接読み込むパックを登録したときに呼ぶ。 */
    public static synchronized void useDirectPack() throws ReflectiveOperationException {
        directPack = true;
        remember();
        replaceDisabled(withCombinedOwners(configured));
    }

    public static synchronized Result apply(Set<?> selected) {
        try {
            remember();
            Set<String> next = new HashSet<>();
            for (Object value : selected) next.add((String) value);
            Set<String> changed = new HashSet<>(next);
            changed.addAll(configured);
            changed.removeIf(name -> next.contains(name) && configured.contains(name));
            if (changed.isEmpty()) return Result.APPLIED;

            Set<String> previous = new HashSet<>(Control.disabled());
            replaceDisabled(withCombinedOwners(next));
            // 「すべて無効」は本体が定数として持つため、切り替えには再起動が必要
            if (Control.allListedDisabled() != (Boolean) Control.get("ALL_DISABLED")) {
                replaceDisabled(previous);
                return Result.NEEDS_RESTART;
            }
            configured = next;
            reloadRules();
            // 本体の方式で作ったパックは、起動時の内容のまま残る
            return directPack ? Result.APPLIED : Result.APPLIED_PARTLY;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("すぐに反映できませんでした。再起動してください", e);
            return Result.NEEDS_RESTART;
        }
    }

    private static void remember() throws ReflectiveOperationException {
        if (configured == null) configured = new HashSet<>(Control.disabled());
    }

    /** データベース上の持ち主が "a,b" の形のものも、片方が無効なら無効にする。 */
    private static Set<String> withCombinedOwners(Set<String> names) throws ReflectiveOperationException {
        Set<String> result = new HashSet<>(names);
        for (Object value : Control.databaseOwners().values()) {
            String owner = (String) value;
            if (owner.indexOf(',') >= 0 && Arrays.stream(owner.split(",")).anyMatch(names::contains)) {
                result.add(owner);
            }
        }
        return result;
    }

    /**
     * DISABLED は変更できない Set なので、中身の Set を新しいものに差し替える。
     * static final フィールド自体は書き換えないため、JIT の最適化と食い違わない。
     */
    @SuppressWarnings({"removal", "deprecation"})
    private static void replaceDisabled(Set<String> names) throws ReflectiveOperationException {
        Field unsafeField = Reflect.field(sun.misc.Unsafe.class, "theUnsafe");
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        Field backing = Class.forName("java.util.Collections$UnmodifiableCollection").getDeclaredField("c");
        unsafe.putObjectVolatile(Control.disabled(), unsafe.objectFieldOffset(backing), new HashSet<>(names));
        CallerCheck.invalidate();
    }

    private static void reloadRules() throws ReflectiveOperationException {
        Class<?> engine = Class.forName("com.jtrans.hc2.HcEngine", false, LiveControl.class.getClassLoader());
        engine.getMethod("reloadDictionaries").invoke(null);
    }

    private LiveControl() {
    }
}
