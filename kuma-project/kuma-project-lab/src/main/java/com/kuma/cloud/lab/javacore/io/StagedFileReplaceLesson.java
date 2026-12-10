package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

/** 对照暂存、放弃和发布文件时目标路径的可见内容。 */
public final class StagedFileReplaceLesson {
    private StagedFileReplaceLesson() {}

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("kuma-staging-lesson-");
        Path target = directory.resolve("catalog.txt");
        try {
            Files.writeString(target, "旧目录", UTF_8);
            // 把新内容写到同目录中的临时文件。写入未完成或被放弃时，读者仍能看到旧文件。
            Path draft = Files.createTempFile(directory, "catalog-", ".tmp");
            try {
                Files.writeString(draft, "放弃的草稿", UTF_8);
                String visible = Files.readString(target, UTF_8);
                check("草稿写入期间目标文件仍为旧目录", "旧目录".equals(visible), visible);
            } finally {
                Files.deleteIfExists(draft);
            }

            Path ready = Files.createTempFile(directory, "catalog-", ".tmp");
            try {
                Files.writeString(ready, "发布后的 Java 目录", UTF_8);
                String mode = replace(ready, target);
                String published = Files.readString(target, UTF_8);
                check("发布后读取完整的新目录，暂存文件已被移走",
                        "发布后的 Java 目录".equals(published) && !Files.exists(ready), mode + " / " + published);
            } finally {
                Files.deleteIfExists(ready);
            }
        } finally {
            Files.deleteIfExists(target);
            Files.deleteIfExists(directory);
        }
    }

    private static String replace(Path ready, Path target) throws IOException {
        // 原子移动受文件系统支持和已有目标处理方式影响。回退至普通替换时明确报告所用方式。
        try {
            Files.move(ready, target, ATOMIC_MOVE, REPLACE_EXISTING);
            return "原子移动";
        } catch (AtomicMoveNotSupportedException | FileAlreadyExistsException unavailable) {
            Files.move(ready, target, REPLACE_EXISTING);
            return "普通替换";
        }
    }
}
