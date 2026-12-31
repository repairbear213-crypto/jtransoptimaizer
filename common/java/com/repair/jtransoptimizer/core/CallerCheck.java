package com.repair.jtransoptimizer.core;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.Collections;
import java.util.Iterator;
import java.util.concurrent.ConcurrentHashMap;

/**
 * TranslationControl の呼び出し元判定を速くする。coremod から呼ばれる。
 * 判定はクラス名ごとに独立しているため、本体に 1 クラスずつ判定させて結果を覚えておく。
 * 戻り値: 1 = 翻訳してよい、0 = してはいけない、-1 = 本体の処理をそのまま使う。
 */
public final class CallerCheck {
    private static final String OWN_PACKAGE = "com.repair.jtransoptimizer.";
    private static final MethodHandle ALLOW_CALLERS = find();
    private static volatile State state;

    /** coremod がない環境(NeoForge)の Mixin から呼ぶ。使えない場合は本体に任せる。 */
    public static boolean shouldTranslate(String text, String owner) {
        int result = tryShouldTranslate(text, owner);
        if (result >= 0) return result == 1;
        return (boolean) original("shouldTranslate", new Class<?>[] {String.class, String.class}, text, owner);
    }

    public static boolean allowCallers(Iterable<String> names) {
        int result = tryAllowCallers(names);
        if (result >= 0) return result == 1;
        return (boolean) original("allowCallers", new Class<?>[] {Iterable.class}, names);
    }

    private static Object original(String name, Class<?>[] types, Object... arguments) {
        try {
            return Control.type("").getMethod(name, types).invoke(null, arguments);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    /** 無効設定が変わるたびに作り直す。 */
    private static final class State {
        final boolean nothingDisabled;
        final ConcurrentHashMap<String, Boolean> classes = new ConcurrentHashMap<>();

        State() throws ReflectiveOperationException {
            nothingDisabled = Control.disabled().isEmpty();
        }
    }

    /** 本体に判定させるための 1 要素の一覧。これが渡されたときは割り込まない。 */
    private record Single(String name) implements Iterable<String> {
        @Override
        public Iterator<String> iterator() {
            return Collections.singleton(name).iterator();
        }
    }

    private static MethodHandle find() {
        try {
            if (!Platform.isSupported()) return null;
            Class<?> control = Class.forName("com.jtrans.control.TranslationControl", false,
                    CallerCheck.class.getClassLoader());
            return MethodHandles.publicLookup().findStatic(control, "allowCallers",
                    MethodType.methodType(boolean.class, Iterable.class));
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("呼び出し元の判定を高速化できません", e);
            return null;
        }
    }

    /** 無効設定を差し替えた後に呼ぶ。 */
    static void invalidate() {
        state = null;
    }

    private static State state() throws ReflectiveOperationException {
        State current = state;
        if (current == null) state = current = new State();
        return current;
    }

    public static int tryAllowCallers(Iterable<String> names) {
        if (ALLOW_CALLERS == null || names instanceof Single) return -1;
        try {
            State current = state();
            for (String name : names) {
                if (!allowed(current, name)) return 0;
            }
            return 1;
        } catch (Throwable e) {
            return -1;
        }
    }

    public static int tryShouldTranslate(String text, String owner) {
        if (ALLOW_CALLERS == null) return -1;
        if (text == null || text.isEmpty()) return 1;
        try {
            State current = state();
            if (current.nothingDisabled && !hasAsciiLetter(text)) return 1;
            if (!allowed(current, owner)) return 0;
            // 全部たどる場合は StackWalker より速いので、本体と同じ方法で集める
            for (StackTraceElement frame : Thread.currentThread().getStackTrace()) {
                String name = frame.getClassName();
                if (!name.startsWith(OWN_PACKAGE) && !allowed(current, name)) return 0;
            }
            return 1;
        } catch (Throwable e) {
            return -1;
        }
    }

    private static boolean allowed(State current, String name) {
        Boolean known = current.classes.get(name);
        if (known != null) return known;
        try {
            boolean result = (boolean) ALLOW_CALLERS.invokeExact((Iterable<String>) new Single(name));
            current.classes.put(name, result);
            return result;
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }

    private static boolean hasAsciiLetter(String text) {
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z') return true;
        }
        return false;
    }

    private CallerCheck() {
    }
}
