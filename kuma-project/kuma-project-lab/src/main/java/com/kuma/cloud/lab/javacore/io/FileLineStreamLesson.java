package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用临时文件观察流的惰性处理、短路和关闭回调。 */
public final class FileLineStreamLesson {
    private FileLineStreamLesson() {}

    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("kuma-line-stream-", ".txt");
        try {
            Files.write(file, List.of("草稿 Java", "发布 Spring", "发布 JDBC"), StandardCharsets.UTF_8);
            List<String> visited = new ArrayList<>();
            List<String> closed = new ArrayList<>();
            try (var published = Files.lines(file, StandardCharsets.UTF_8)
                    .filter(line -> {
                        visited.add(line);
                        return line.startsWith("发布 ");
                    })
                    .onClose(() -> closed.add("short-circuit"))) {
                check("构建管道时尚未运行过滤器", visited.isEmpty(), visited);
                String first = published.findFirst().orElseThrow();
                check("找到首条发布记录后停止过滤，关闭回调尚未执行",
                        first.equals("发布 Spring") && visited.equals(List.of("草稿 Java", "发布 Spring"))
                                && closed.isEmpty(),
                        List.of(first, visited, closed));
            }
            check("退出 try 后运行关闭回调", closed.equals(List.of("short-circuit")), closed);

            var processingFailure = new IllegalArgumentException("模拟处理首行失败");
            var firstCloseFailure = new IllegalStateException("第一个关闭回调失败");
            var secondCloseFailure = new IllegalStateException("第二个关闭回调失败");
            try (var lines = Files.lines(file, StandardCharsets.UTF_8)
                    .onClose(() -> {
                        closed.add("first-close-handler");
                        throw firstCloseFailure;
                    })
                    .onClose(() -> {
                        closed.add("second-close-handler");
                        throw secondCloseFailure;
                    })) {
                lines.forEach(line -> {
                    throw processingFailure;
                });
                throw new IllegalStateException("临时文件应至少有一行");
            } catch (IllegalArgumentException failure) {
                check("处理失败后，两个关闭回调仍按注册顺序执行",
                        closed.equals(List.of("short-circuit", "first-close-handler", "second-close-handler")), closed);
                check("调用方收到原始处理异常，两个关闭异常按层保留",
                        failure == processingFailure && List.of(failure.getSuppressed()).equals(List.of(firstCloseFailure))
                                && List.of(firstCloseFailure.getSuppressed()).equals(List.of(secondCloseFailure)),
                        List.of(failure, firstCloseFailure, secondCloseFailure));
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }
}
