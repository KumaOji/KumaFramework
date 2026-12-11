package com.kuma.cloud.lab.spring.context;

import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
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
        Path compactArchive = working.resolve("compact.jar");
        try {
            Files.createDirectories(index.getParent());
            Files.writeString(index, "目录索引");
            Files.writeString(index.resolveSibling("notes.csv"), "excluded");
            writeArchive(archive, "归档索引", true);
            writeArchive(compactArchive, "无目录条目的归档索引", false);

            URL[] classpath = {loose.toUri().toURL(), archive.toUri().toURL(), compactArchive.toUri().toURL()};
            try (var loader = new URLClassLoader(classpath, null)) {
                var resolver = new PathMatchingResourcePatternResolver(loader);
                // 该归档只在实验期间存在，避免 JAR 连接缓存继续持有 Windows 文件句柄。
                resolver.setUseCaches(false);
                String first = resolver.getResource("classpath:" + INDEX).getContentAsString(UTF_8);
                check("classpath: 按这个类加载器的顺序找到第一个同名资源",
                        "目录索引".equals(first), first);

                var fileUrls = Collections.list(loader.getResources(INDEX));
                var directoryUrls = Collections.list(loader.getResources(CATALOG));
                check("Java 类加载器能枚举三份同名文件，却只能枚举两个目录入口",
                        fileUrls.size() == 3 && directoryUrls.size() == 2, List.of(fileUrls, directoryUrls));

                var exact = readLocations(resolver.getResources("classpath*:" + INDEX));
                var withDirectory = List.of(new LocatedText("file", "目录索引"), new LocatedText("jar", "归档索引"));
                check("classpath*: 精确路径找到全部三份索引",
                        exact.size() == 3 && exact.containsAll(withDirectory)
                                && exact.contains(new LocatedText("jar", "无目录条目的归档索引")), exact);

                var wildcard = readLocations(resolver.getResources("classpath*:" + CATALOG + "*.txt"));
                check("classpath*: 通配符只遍历找到的两个目录入口",
                        wildcard.size() == 2 && wildcard.containsAll(withDirectory), wildcard);
            }
        } finally {
            Files.deleteIfExists(compactArchive);
            Files.deleteIfExists(archive);
            Files.deleteIfExists(index.resolveSibling("notes.csv"));
            Files.deleteIfExists(index);
            Files.deleteIfExists(index.getParent());
            Files.deleteIfExists(loose);
            Files.deleteIfExists(working);
        }
    }

    private static List<LocatedText> readLocations(Resource[] resources) throws IOException {
        var locations = new ArrayList<LocatedText>();
        for (var resource : resources) {
            locations.add(new LocatedText(resource.getURL().getProtocol(), resource.getContentAsString(UTF_8)));
        }
        return locations;
    }

    private static void writeArchive(Path archive, String text, boolean includeDirectoryEntry) throws IOException {
        try (var output = new JarOutputStream(Files.newOutputStream(archive))) {
            if (includeDirectoryEntry) {
                output.putNextEntry(new JarEntry(CATALOG));
                output.closeEntry();
            }
            output.putNextEntry(new JarEntry(INDEX));
            output.write(text.getBytes(UTF_8));
            output.closeEntry();
        }
    }

    record LocatedText(String protocol, String text) {}
}
