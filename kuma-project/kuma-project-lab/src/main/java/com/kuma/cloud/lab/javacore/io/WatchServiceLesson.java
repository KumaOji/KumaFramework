package com.kuma.cloud.lab.javacore.io;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.WatchEvent;
import java.nio.file.WatchService;
import java.util.concurrent.TimeUnit;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.file.StandardWatchEventKinds.ENTRY_CREATE;
import static java.nio.file.StandardWatchEventKinds.ENTRY_DELETE;
import static java.nio.file.StandardWatchEventKinds.OVERFLOW;

/** 在独立临时目录中观察创建和删除通知，并复用已重置的监听键。 */
public final class WatchServiceLesson {
    private WatchServiceLesson() {}

    public static void main(String[] args) throws Exception {
        Path directory = Files.createTempDirectory("kuma-watch-");
        Path notes = directory.resolve("notes.txt");
        try (var watcher = directory.getFileSystem().newWatchService()) {
            directory.register(watcher, ENTRY_CREATE, ENTRY_DELETE);

            Files.writeString(notes, "课程笔记");
            Path created = await(watcher, ENTRY_CREATE, notes.getFileName());
            check("事件给出相对路径，结合监听目录定位新文件",
                    !created.isAbsolute() && directory.resolve(created).equals(notes), created);

            Files.delete(notes);
            Path deleted = await(watcher, ENTRY_DELETE, notes.getFileName());
            check("重置监听键后可收到同一条目的删除通知",
                    deleted.equals(created) && Files.notExists(notes), deleted);
        } finally {
            Files.deleteIfExists(notes);
            Files.deleteIfExists(directory);
        }
    }

    private static Path await(WatchService watcher, WatchEvent.Kind<Path> expected, Path name)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(8);
        long remaining;
        while ((remaining = deadline - System.nanoTime()) > 0) {
            var key = watcher.poll(remaining, TimeUnit.NANOSECONDS);
            if (key == null) {
                break;
            }
            Path match = null;
            for (var event : key.pollEvents()) {
                if (event.kind() == OVERFLOW) {
                    throw new IllegalStateException("事件可能丢失，需要重新扫描目录");
                }
                if (event.kind() == expected && event.context() instanceof Path path && name.equals(path)) {
                    match = path;
                }
            }
            // pollEvents 取出本批事件，reset 才让已处理的键准备接收下一批。
            if (!key.reset()) {
                throw new IllegalStateException("监听键已失效");
            }
            if (match != null) {
                return match;
            }
        }
        throw new IllegalStateException("未在时限内收到 " + expected.name() + " " + name);
    }
}
