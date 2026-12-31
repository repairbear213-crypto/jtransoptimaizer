package com.repair.jtransoptimizer.core;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** config/jtrans/filtered-packs-v2 に残った、今回使っていないコピーを裏で削除する。 */
public final class CacheCleaner {
    public static void start() {
        Thread thread = new Thread(CacheCleaner::clean, "JTransOptimizer cache cleanup");
        thread.setDaemon(true);
        thread.setPriority(Thread.MIN_PRIORITY);
        thread.start();
    }

    static void clean() {
        try {
            Path cache = (Path) Control.get("CACHE");
            if (!Files.isDirectory(cache, LinkOption.NOFOLLOW_LINKS)) return;
            Set<Object> used = new HashSet<>();
            synchronized (Control.type("")) {
                used.addAll(((Map<?, ?>) Control.get("PATHS")).values());
            }
            try (DirectoryStream<Path> entries = Files.newDirectoryStream(cache)) {
                for (Path entry : entries) {
                    String name = entry.getFileName().toString();
                    // 本体が作る名前のフォルダだけを対象にする
                    if (!used.contains(entry) && Files.isDirectory(entry, LinkOption.NOFOLLOW_LINKS)
                            && (name.matches("[0-9a-f]{64}") || name.startsWith("building-"))) {
                        delete(entry);
                        Log.info("使っていないコピーを削除しました: " + name);
                    }
                }
            }
        } catch (IOException | ReflectiveOperationException | RuntimeException e) {
            Log.warn("古いコピーを削除できませんでした", e);
        }
    }

    /** リンク先はたどらない。 */
    private static void delete(Path root) throws IOException {
        Files.walkFileTree(root, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path directory, IOException error) throws IOException {
                if (error != null) throw error;
                Files.delete(directory);
                return FileVisitResult.CONTINUE;
            }
        });
    }

    private CacheCleaner() {
    }
}
