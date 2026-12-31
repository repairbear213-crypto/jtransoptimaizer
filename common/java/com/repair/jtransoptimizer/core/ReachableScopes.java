package com.repair.jtransoptimizer.core;

import java.util.HashSet;
import java.util.Set;
import java.util.TreeSet;

/** 呼び出し元になり得るクラスかどうかを、読み込まれているパッケージ一覧から判定する。 */
final class ReachableScopes {
    /** 末尾に "." を付けたパッケージ名。null の場合は何も外さない。 */
    private final TreeSet<String> packages;

    ReachableScopes(Set<String> names) {
        if (names == null) {
            packages = null;
            return;
        }
        packages = new TreeSet<>();
        for (String name : names) packages.add(name + ".");
    }

    static ReachableScopes ofGame() {
        Set<String> names = new HashSet<>();
        collect(ReachableScopes.class.getModule().getLayer(), names, new HashSet<>());
        // ゲーム本体が見つからない環境では判定を信用しない
        return new ReachableScopes(names.contains("net.minecraft.client") ? names : null);
    }

    private static void collect(ModuleLayer layer, Set<String> names, Set<ModuleLayer> seen) {
        if (layer == null || !seen.add(layer)) return;
        for (Module module : layer.modules()) names.addAll(module.getPackages());
        for (ModuleLayer parent : layer.parents()) collect(parent, names, seen);
    }

    /** 迷う場合は true(ルールを残す)。 */
    boolean contains(String scope, boolean exactClass) {
        if (packages == null || scope == null || scope.startsWith("net.minecraft.")
                || scope.startsWith("com.mojang.") || scope.startsWith("java.")) {
            return true;
        }
        if (!exactClass) {
            // 指定がパッケージ名の途中までの場合
            String next = packages.ceiling(scope);
            if (next != null && next.startsWith(scope)) return true;
        }
        // 指定の中に、存在するパッケージが含まれる場合
        for (int dot = scope.indexOf('.'); dot >= 0; dot = scope.indexOf('.', dot + 1)) {
            if (packages.contains(scope.substring(0, dot + 1))) return true;
        }
        return false;
    }
}
