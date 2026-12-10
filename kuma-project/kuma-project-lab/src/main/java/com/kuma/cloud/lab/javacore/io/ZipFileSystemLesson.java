package com.kuma.cloud.lab.javacore.io;

import java.nio.file.ClosedFileSystemException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 通过 NIO Path 和 Files 创建、编辑并重新打开 ZIP 归档。 */
public final class ZipFileSystemLesson {
    private ZipFileSystemLesson() {}

    public static void main(String[] args) throws Exception {
        Path working = Files.createTempDirectory("kuma-zipfs-");
        Path archive = working.resolve("lessons.zip");
        try {
            Path previousEntry;
            try (var zip = FileSystems.newFileSystem(archive, Map.of("create", "true"))) {
                var section = Files.createDirectory(zip.getPath("/lessons"));
                previousEntry = Files.writeString(section.resolve("java.txt"), "Java 实验");
                Files.writeString(section.resolve("spring.txt"), "Spring 实验");
            }

            boolean closedPath = false;
            try {
                Files.readString(previousEntry);
            } catch (ClosedFileSystemException expected) {
                closedPath = true;
            }
            check("归档仍是主机文件，但旧条目路径所属的文件系统已经关闭",
                    Files.isRegularFile(archive) && closedPath, archive.getFileName());

            try (var reopened = FileSystems.newFileSystem(archive)) {
                var section = reopened.getPath("/lessons");
                try (var children = Files.list(section)) {
                    var names = children.map(path -> path.getFileName().toString()).sorted().toList();
                    check("重新打开后能按目录列出归档内的文件",
                            names.equals(List.of("java.txt", "spring.txt")), names);
                }
                String content = Files.readString(section.resolve("java.txt"));
                check("重新取得的条目路径能读回写入的 UTF-8 内容", content.equals("Java 实验"), content);
            }
        } finally {
            Files.deleteIfExists(archive);
            Files.deleteIfExists(working);
        }
    }
}
