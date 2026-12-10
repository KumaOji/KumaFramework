package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 在临时文件上练习 Path、UTF-8 和逐行读取。 */
public final class Utf8FileLesson {
    private Utf8FileLesson() {}

    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("kuma-utf8-lesson-", ".txt");
        try {
            // 文件保存的是字节。约定 UTF-8 时应在读写两端明确指定编码。
            String text = "Java\n基础";
            Files.writeString(file, text, StandardCharsets.UTF_8);
            check("中文占多个 UTF-8 字节，文件大小为 11",
                    text.length() == 7 && Files.size(file) == 11 && text.equals(Files.readString(file, StandardCharsets.UTF_8)),
                    text.length() + " 个 UTF-16 代码单元 / " + Files.size(file) + " 字节");

            // BufferedReader 可以逐行消费。readLine 去掉换行符，到文件末尾返回 null。
            try (var reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                List<String> lines = List.of(reader.readLine(), reader.readLine());
                check("两行内容完整，第三次读取到文件末尾",
                        lines.equals(List.of("Java", "基础")) && reader.readLine() == null, lines);
            }

            // ASCII 无法解释这些 UTF-8 中文字节。编码不匹配时，解码可能失败。
            try {
                Files.readString(file, StandardCharsets.US_ASCII);
                throw new IllegalStateException("包含中文的 UTF-8 文件无法用 ASCII 解码");
            } catch (CharacterCodingException expected) {
                check("用错误字符集读取时报告解码异常", true, expected.getClass().getSimpleName());
            }
        } finally {
            // 此时 reader 已关闭，Windows 也可以删除这个临时文件。
            Files.deleteIfExists(file);
        }
    }
}
