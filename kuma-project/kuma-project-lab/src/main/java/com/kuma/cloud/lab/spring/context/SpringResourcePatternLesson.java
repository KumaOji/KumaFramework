package com.kuma.cloud.lab.spring.context;

import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 从隔离的目录和 JAR 中查找同名类路径资源。 */
public final class SpringResourcePatternLesson {
    private static final String CATALOG = "kuma-lab-catalog/";
    private static final String INDEX = CATALOG + "index.txt";

    private SpringResourcePatternLesson() {}

    public static void main(String[] args) throws IOException {
        Path working = Files.createTempDirectory("kuma-resource-pattern-");
        Path loose = working.resolve("loose");
        Path index = loose.resolve(INDEX);
        Path archive = working.resolve("bundle.jar");
        try {
            Files.createDirectories(index.getParent());
            Files.writeString(index, "目录索引");
            Files.writeString(index.resolveSibling("notes.csv"), "excluded");
            writeArchive(archive);

            try (var loader = new URLClassLoader(new URL[]{loose.toUri().toURL(), archive.toUri().toURL()}, null)) {
                var resolver = new PathMatchingResourcePatternResolver(loader);
                // 该归档只在实验期间存在，避免 JAR 连接缓存继续持有 Windows 文件句柄。
                resolver.setUseCaches(false);
                String first = resolver.getResource("classpath:" + INDEX).getContentAsString(UTF_8);
                check("classpath: 按这个类加载器的顺序找到第一个同名资源",
                        "目录索引".equals(first), first);

                var matched = new ArrayList<LocatedText>();
                for (var resource : resolver.getResources("classpath*:" + CATALOG + "*.txt")) {
                    matched.add(new LocatedText(resource.getURL().getProtocol(), resource.getContentAsString(UTF_8)));
                }
                check("classpath*: 的通配符找到目录和 JAR 中的两个文本资源",
                        matched.size() == 2 && matched.containsAll(List.of(
                                new LocatedText("file", "目录索引"), new LocatedText("jar", "归档索引"))),
                        matched);
            }
        } finally {
            Files.deleteIfExists(archive);
            Files.deleteIfExists(index.resolveSibling("notes.csv"));
            Files.deleteIfExists(index);
            Files.deleteIfExists(index.getParent());
            Files.deleteIfExists(loose);
            Files.deleteIfExists(working);
        }
    }

    private static void writeArchive(Path archive) throws IOException {
        try (var output = new JarOutputStream(Files.newOutputStream(archive))) {
            output.putNextEntry(new JarEntry(CATALOG));
            output.closeEntry();
            output.putNextEntry(new JarEntry(INDEX));
            output.write("归档索引".getBytes(UTF_8));
            output.closeEntry();
        }
    }

    record LocatedText(String protocol, String text) {}
}
