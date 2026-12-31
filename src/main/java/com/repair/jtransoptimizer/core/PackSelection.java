package com.repair.jtransoptimizer.core;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 本体が選んだファイル(パック内の場所 → jar 内の場所)と、有効・無効の判定。 */
public final class PackSelection {
    /** 本体のパック作成クラスごとの違い。namespace が null の場合は jar 内の場所から決まる。 */
    public record Layout(String packClass, String prefix, String indexReader, String assetReader, String expose,
                         String resource, String namespace, String assetResource, String assetDestination) {
        public static final Layout V1201 = new Layout("HeapFiltered1201Pack", "resourcepacks/jtrans_1201/",
                "readIndex", "readAssetIndex", "shouldExpose", "resource", null, "resource", "destination");
        public static final Layout NEOFORGE_1211 = new Layout("HeapFiltered1211Pack", "resourcepacks/jtrans_1211/",
                "readIndex", "readAssetIndex", "shouldExpose", "resourcePath", "namespace",
                "resourcePath", "destinationPath");
        public static final Layout FORGE_1211 = new Layout("HeapFilteredForge1211Pack", "resourcepacks/jtrans_1211/",
                "readIndex", "readAssets", "expose", "resource", null, "resource", "dst");
    }

    private final Map<String, String> sources;
    private final Set<String> namespaces = new HashSet<>();
    private final MethodHandle allowResource;

    PackSelection(Map<String, String> sources, MethodHandle allowResource) {
        this.sources = sources;
        this.allowResource = allowResource;
        for (String file : sources.keySet()) {
            String[] parts = file.split("/", 3);
            if (parts.length == 3) namespaces.add(parts[1]);
        }
    }

    /** 本体の索引と選択条件(導入済みの mod のみ)をそのまま使う。 */
    public static PackSelection load(Layout layout) throws ReflectiveOperationException {
        ClassLoader loader = PackSelection.class.getClassLoader();
        Class<?> pack = Class.forName("com.jtrans.universal." + layout.packClass(), false, loader);
        Map<String, String> sources = new LinkedHashMap<>();
        List<Object> entries = exposed(pack, layout.indexReader(), "Entry", layout.expose());
        if (entries == null) return null;
        for (Object entry : entries) {
            String source = text(entry, layout.resource());
            String destination = layout.namespace() == null ? source.substring(layout.prefix().length())
                    : "assets/" + text(entry, layout.namespace()) + "/lang/ja_jp.json";
            sources.put(destination, source);
        }
        List<Object> assets = exposed(pack, layout.assetReader(), "AssetEntry", layout.expose());
        if (assets != null) {
            for (Object entry : assets) {
                sources.put(text(entry, layout.assetDestination()), text(entry, layout.assetResource()));
            }
        }
        if (layout == Layout.FORGE_1211) addConditionals(pack, sources);
        MethodHandle allow = MethodHandles.publicLookup().findStatic(Control.type(""), "allowResource",
                MethodType.methodType(boolean.class, String.class));
        return new PackSelection(sources, allow);
    }

    /** Forge 1.21.1 は、特定の mod がある場合に結合済みの翻訳へ差し替える。 */
    private static void addConditionals(Class<?> pack, Map<String, String> sources)
            throws ReflectiveOperationException {
        Method method = pack.getDeclaredMethod("conditionals");
        method.setAccessible(true);
        Set<?> active = (Set<?>) method.invoke(null);
        String merged = "META-INF/jtrans/heap/conditional-merged/";
        if (active.contains("idas")) {
            sources.put("assets/idas/lang/ja_jp.json", merged + "idas/ja_jp.json");
        }
        if (active.contains("integrated_villages")) {
            sources.put("assets/integrated_villages/lang/ja_jp.json", "resourcepacks/"
                    + "jtrans_1211_cond_integrated_villages/assets/integrated_villages/lang/ja_jp.json");
        }
        if (active.contains("sophisticatedstorage_productivetrees")) {
            sources.put("assets/sophisticatedstorage/lang/ja_jp.json",
                    merged + "sophisticatedstorage_productivetrees/ja_jp.json");
        }
    }

    /** 索引が空の場合は null。 */
    private static List<Object> exposed(Class<?> pack, String reader, String entryName, String exposeName)
            throws ReflectiveOperationException {
        Method read = pack.getDeclaredMethod(reader);
        read.setAccessible(true);
        List<?> entries = (List<?>) read.invoke(null);
        if (entries.isEmpty()) return null;
        Class<?> entryType = Class.forName(pack.getName() + "$" + entryName, false, pack.getClassLoader());
        Method expose = pack.getDeclaredMethod(exposeName, entryType);
        expose.setAccessible(true);
        List<Object> result = new ArrayList<>();
        for (Object entry : entries) {
            if ((boolean) expose.invoke(null, entry)) result.add(entry);
        }
        return result;
    }

    private static String text(Object entry, String field) throws ReflectiveOperationException {
        return (String) Reflect.field(entry.getClass(), field).get(entry);
    }

    public int size() {
        return sources.size();
    }

    /** 読ませる場合は jar 内の場所、そうでなければ null。 */
    public String source(String path) {
        String source = sources.get(path);
        return source != null && enabled(path) ? source : null;
    }

    /** 指定のフォルダ以下で、今読ませてよいファイル。 */
    public Map<String, String> list(String namespace, String folder) {
        Map<String, String> result = new LinkedHashMap<>();
        if (!namespaces.contains(namespace)) return result;
        String prefix = "assets/" + namespace + "/" + (folder.isEmpty() ? "" : folder + "/");
        sources.forEach((path, source) -> {
            if (path.startsWith(prefix) && enabled(path)) {
                result.put(path.substring(("assets/" + namespace + "/").length()), source);
            }
        });
        return result;
    }

    public Set<String> namespaces() {
        Set<String> result = new HashSet<>();
        for (String namespace : namespaces) {
            if (enabled("assets/" + namespace + "/x")) result.add(namespace);
        }
        return result;
    }

    private boolean enabled(String path) {
        try {
            return (boolean) allowResource.invokeExact(path);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
