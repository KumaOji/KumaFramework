package com.kuma.cloud.lab.javacore.text;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证基址尾斜杠、根路径和 URI 的原始组件。 */
public final class UriResolutionLesson {
    private UriResolutionLesson() {}

    public static void main(String[] args) throws URISyntaxException {
        URI directory = URI.create("https://example.test/lessons/");
        URI resource = URI.create("https://example.test/lessons");
        URI relative = URI.create("java");
        URI underDirectory = directory.resolve(relative);
        URI nextToResource = resource.resolve(relative);
        check("基址带尾斜杠时保留目录，缺少斜杠时替换最后一个路径段",
                "/lessons/java".equals(underDirectory.getPath()) && "/java".equals(nextToResource.getPath())
                        && directory.relativize(underDirectory).equals(relative),
                List.of(underDirectory, nextToResource));

        URI fromRoot = directory.resolve("/index");
        check("以斜杠开头的引用从同一主机的根路径解析",
                fromRoot.equals(URI.create("https://example.test/index")), fromRoot);

        var components = new URI("https", "example.test", "/lessons/Java basics+", null, null);
        check("原始路径保留百分号转义，解码后的路径仍保留字面加号",
                "/lessons/Java%20basics+".equals(components.getRawPath())
                        && "/lessons/Java basics+".equals(components.getPath()),
                List.of(components.getRawPath(), components.getPath()));
    }
}
