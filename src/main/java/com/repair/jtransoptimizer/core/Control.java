package com.repair.jtransoptimizer.core;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.Set;

/** TranslationControl の内部へのアクセス。 */
final class Control {
    static Class<?> type(String suffix) throws ClassNotFoundException {
        return Class.forName("com.jtrans.control.TranslationControl" + suffix, false, Control.class.getClassLoader());
    }

    static Object get(String name) throws ReflectiveOperationException {
        return Reflect.field(type(""), name).get(null);
    }

    @SuppressWarnings("unchecked")
    static Set<String> disabled() throws ReflectiveOperationException {
        return (Set<String>) get("DISABLED");
    }

    static Map<?, ?> databaseOwners() throws ReflectiveOperationException {
        return (Map<?, ?>) Reflect.field(type("$DatabaseOwners"), "OWNERS").get(null);
    }

    static boolean allListedDisabled() throws ReflectiveOperationException {
        Method method = type("").getDeclaredMethod("allListedDisabled");
        method.setAccessible(true);
        return (boolean) method.invoke(null);
    }

    private Control() {
    }
}
