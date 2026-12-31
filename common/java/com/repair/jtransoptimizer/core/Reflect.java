package com.repair.jtransoptimizer.core;

import java.lang.reflect.Field;

final class Reflect {
    static Field field(Class<?> owner, String name) throws ReflectiveOperationException {
        Field field = owner.getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }

    private Reflect() {
    }
}
