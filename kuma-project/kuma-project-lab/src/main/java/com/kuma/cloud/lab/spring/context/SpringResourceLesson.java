package com.kuma.cloud.lab.spring.context;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.FileSystemResource;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 用真实的临时 JAR 对照 Spring Resource 的文件访问与流访问。 */
public final class SpringResourceLesson {
    private static final String ENTRY = "lesson/resources/title.txt";
    private static final String TITLE = "Spring 资源";

    private SpringResourceLesson() {}

    public static void main(String[] args) throws IOException {
        Path archive = Files.createTempFile("kuma-resource-lesson-", ".jar");
        try {
            try (var output = new JarOutputStream(Files.newOutputStream(archive))) {
                output.putNextEntry(new JarEntry(ENTRY));
                output.write(TITLE.getBytes(UTF_8));
                output.closeEntry();
            }

            // 外层 JAR 本身是真实文件。ClassPathResource 指向的是 JAR 内部的条目。
            var jarFile = new FileSystemResource(archive);
            try (var loader = new URLClassLoader(new URL[]{archive.toUri().toURL()}, null)) {
                var resource = new ClassPathResource(ENTRY, loader);
                String protocol = resource.getURL().getProtocol();
                check("外层是普通文件，内部资源有 jar URL",
                        jarFile.getFile().isFile() && resource.exists() && protocol.equals("jar"),
                        List.of(jarFile.isFile(), protocol));

                // IDE 中资源可能以文件存在，打包后却不再有独立的文件路径。
                try {
                    resource.getFile();
                    throw new IllegalStateException("JAR 条目无法作为普通文件打开");
                } catch (FileNotFoundException expected) {
                    check("对 JAR 条目调用 getFile 会抛异常", true, expected.getClass().getSimpleName());
                }

                // 通过 InputStream 读取字节并自行选择编码，适用于目录资源和 JAR 条目。
                try (var input = resource.getInputStream()) {
                    String text = new String(input.readAllBytes(), UTF_8);
                    check("使用流仍可读取打包后的 UTF-8 内容", TITLE.equals(text), text);
                }
            }
        } finally {
            // 先关闭流和类加载器后再删临时 JAR，避免 Windows 保留文件句柄。
            Files.deleteIfExists(archive);
        }
    }
}
