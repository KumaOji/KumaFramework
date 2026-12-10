package com.kuma.cloud.lab.javacore.io;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Properties 的字节流、字符流加载和默认值查找。 */
public final class PropertiesEncodingLesson {
    private PropertiesEncodingLesson() {}

    public static void main(String[] args) throws IOException {
        var defaults = new Properties();
        defaults.setProperty("region", "sg");
        defaults.setProperty("format", "text");

        String title = "课程";
        byte[] utf8 = ("title=" + title + "\nregion=hk\n").getBytes(StandardCharsets.UTF_8);
        var direct = new Properties();
        direct.load(new ByteArrayInputStream(utf8));
        String readAsLatin1 = new String(title.getBytes(StandardCharsets.UTF_8), StandardCharsets.ISO_8859_1);

        var interpreted = new Properties(defaults);
        try (var reader = new InputStreamReader(new ByteArrayInputStream(utf8), StandardCharsets.UTF_8)) {
            interpreted.load(reader);
        }
        check("字节流按 ISO-8859-1 解释，指定 UTF-8 的 Reader 读回中文",
                readAsLatin1.equals(direct.getProperty("title")) && !title.equals(direct.getProperty("title"))
                        && title.equals(interpreted.getProperty("title")), interpreted.getProperty("title"));

        var escaped = new Properties();
        escaped.load(new ByteArrayInputStream("title=\\u8BFE\\u7A0B\n".getBytes(StandardCharsets.US_ASCII)));
        check("传统字节流也能读取 properties 格式的 Unicode 转义",
                title.equals(escaped.getProperty("title")), escaped.getProperty("title"));

        check("getProperty 和 stringPropertyNames 会查找默认值，实例键集合只含本地键",
                "hk".equals(interpreted.getProperty("region")) && "text".equals(interpreted.getProperty("format"))
                        && interpreted.stringPropertyNames().equals(Set.of("title", "region", "format"))
                        && interpreted.keySet().equals(Set.of("title", "region")),
                List.of(interpreted.getProperty("region"), interpreted.getProperty("format")));
    }
}
