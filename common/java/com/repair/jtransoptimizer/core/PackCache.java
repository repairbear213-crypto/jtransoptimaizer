package com.repair.jtransoptimizer.core;

import java.util.Map;

/** JtPack が保持し続ける展開済みデータ(最大 24MB)を解放する。必要になれば本体が再展開する。 */
public final class PackCache {
    public static void release() {
        try {
            Class<?> pack = Class.forName("com.jtransdb.JtPack", false, PackCache.class.getClassLoader());
            Object index = Reflect.field(pack, "index").get(null);
            if (index == null) return;
            Class<?> type = index.getClass();
            // 本体の chunk() と同じロックを取る
            synchronized (index) {
                ((Map<?, ?>) Reflect.field(type, "cache").get(index)).clear();
                Reflect.field(type, "cachedBytes").setInt(index, 0);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("展開キャッシュを解放できませんでした", e);
        }
    }

    private PackCache() {
    }
}
