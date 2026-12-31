package com.repair.jtransoptimizer.core;

import java.util.concurrent.ConcurrentHashMap;

/** 上限に達したら全消去する、ロックの軽い判定キャッシュ。 */
final class BoundedCache {
    private static final int MAX_ENTRIES = 20_000;
    private static final int MAX_KEY_LENGTH = 512;
    private final ConcurrentHashMap<String, Boolean> map = new ConcurrentHashMap<>();

    Boolean get(String key) {
        return map.get(key);
    }

    void put(String key, boolean value) {
        if (key.length() > MAX_KEY_LENGTH) return;
        if (map.size() >= MAX_ENTRIES) map.clear();
        map.put(key, value);
    }
}
