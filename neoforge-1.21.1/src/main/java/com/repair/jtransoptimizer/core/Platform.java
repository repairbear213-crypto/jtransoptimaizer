package com.repair.jtransoptimizer.core;

import java.nio.file.Path;
import java.util.Set;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.fml.loading.LoadingModList;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.fml.util.thread.EffectiveSide;

/** ローダーごとに違う処理。 */
public final class Platform {
    /** 内部の作りを確認した jtrans のバージョン。 */
    private static final Set<String> SUPPORTED = Set.of("1.9.5", "1.9.6");
    public static final String JTRANS_VERSION = "1.9.5 / 1.9.6";

    /** client_side で、対応バージョンの jtrans がある場合だけ有効にする。 */
    public static boolean isSupported() {
        if (FMLEnvironment.dist != Dist.CLIENT) return false;
        ModFileInfo file = LoadingModList.get().getModFileById("jtrans");
        return file != null && !file.getMods().isEmpty()
                && SUPPORTED.contains(file.getMods().get(0).getVersion().toString());
    }

    /** 統合サーバー(シングルプレイ・LAN ホスト)のスレッドかどうか。 */
    public static boolean isServerThread() {
        return EffectiveSide.get().isServer();
    }

    public static Path jtransFile(String path) {
        return ModList.get().getModFileById("jtrans").getFile().findResource(path.split("/"));
    }

    private Platform() {
    }
}
