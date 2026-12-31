package com.repair.jtransoptimizer.client;

import com.repair.jtransoptimizer.core.LiveControl;
import com.repair.jtransoptimizer.core.Log;
import com.repair.jtransoptimizer.core.PackSelection;
import com.repair.jtransoptimizer.core.Platform;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.PathPackResources;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.server.packs.resources.IoSupplier;
import java.util.Optional;
import net.minecraft.server.packs.PackLocationInfo;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackSelectionConfig;
import net.neoforged.neoforge.event.AddPackFindersEvent;

/** jar 内の翻訳ファイルを、コピーせずにそのまま読むリソースパック。 */
public final class DirectPack extends PathPackResources {
    private final PackSelection selection;

    private DirectPack(PackLocationInfo info, Path root, PackSelection selection) {
        super(info, root);
        this.selection = selection;
    }

    /** 失敗した場合は false を返し、本体の方式に任せる。 */
    public static boolean register(Object object) {
        try {
            if (!(object instanceof AddPackFindersEvent event) || event.getPackType() != PackType.CLIENT_RESOURCES) {
                return false;
            }
            Path root = Platform.jtransFile(PackSelection.Layout.NEOFORGE_1211.prefix());
            if (!Files.isRegularFile(root.resolve("pack.mcmeta"))) return false;
            PackSelection selection = PackSelection.load(PackSelection.Layout.NEOFORGE_1211);
            if (selection == null) return false;
            // ID は本体と同じにして、パックの並び順の設定を引き継ぐ
            PackLocationInfo info = new PackLocationInfo("jtrans_heap_1211",
                    Component.literal("JTrans 1.21.1 translations"), PackSource.BUILT_IN, Optional.empty());
            Pack pack = Pack.readMetaAndCreate(info, new Pack.ResourcesSupplier() {
                @Override
                public PackResources openPrimary(PackLocationInfo location) {
                    return new DirectPack(location, root, selection);
                }

                @Override
                public PackResources openFull(PackLocationInfo location, Pack.Metadata metadata) {
                    return openPrimary(location);
                }
            }, PackType.CLIENT_RESOURCES, new PackSelectionConfig(true, Pack.Position.TOP, false));
            if (pack == null) return false;
            event.addRepositorySource(consumer -> consumer.accept(pack));
            LiveControl.useDirectPack();
            Log.info("翻訳パックを jar から直接読み込みます(" + selection.size() + " ファイル)");
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Log.warn("直接読み込めないため、本体の方式を使います", e);
            return false;
        }
    }

    @Override
    public IoSupplier<InputStream> getResource(PackType type, ResourceLocation location) {
        if (type != PackType.CLIENT_RESOURCES) return null;
        String source = selection.source("assets/" + location.getNamespace() + "/" + location.getPath());
        return source == null ? null : IoSupplier.create(Platform.jtransFile(source));
    }

    @Override
    public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
        if (type != PackType.CLIENT_RESOURCES) return;
        selection.list(namespace, path).forEach((file, source) -> {
            ResourceLocation location = ResourceLocation.tryBuild(namespace, file);
            if (location != null) output.accept(location, IoSupplier.create(Platform.jtransFile(source)));
        });
    }

    @Override
    public Set<String> getNamespaces(PackType type) {
        return type == PackType.CLIENT_RESOURCES ? selection.namespaces() : Set.of();
    }
}
