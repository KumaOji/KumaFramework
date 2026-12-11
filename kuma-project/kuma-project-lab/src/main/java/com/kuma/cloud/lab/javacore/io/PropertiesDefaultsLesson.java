package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.util.List;
import java.util.Properties;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Properties 的默认值链、仅保存覆盖项与保存完整快照。 */
public final class PropertiesDefaultsLesson {
    private PropertiesDefaultsLesson() {}

    public static void main(String[] args) throws IOException {
        var base = new Properties();
        base.setProperty("region", "sg");
        base.setProperty("format", "text");
        base.setProperty("page-size", "20");

        var regional = new Properties(base);
        regional.setProperty("region", "hk");
        var local = new Properties(regional);
        local.setProperty("page-size", "5");
        check("本地值覆盖默认值，其他键沿两层默认值查找",
                "5".equals(local.getProperty("page-size")) && "hk".equals(local.getProperty("region"))
                        && "text".equals(local.getProperty("format")), local.stringPropertyNames());

        // store 只输出当前实例的本地条目。重新加载时，由调用方决定是否提供原默认值链。
        var saved = roundTrip(local);
        check("保存再加载时只得到本地覆盖项",
                saved.keySet().equals(Set.of("page-size")) && "5".equals(saved.getProperty("page-size")),
                saved);

        var flattened = new Properties();
        for (String key : local.stringPropertyNames()) {
            flattened.setProperty(key, local.getProperty(key));
        }
        var snapshot = roundTrip(flattened);
        regional.setProperty("region", "tw");
        local.remove("page-size");
        check("默认值链继续反映修改，保存过的完整快照保留当时的有效值",
                "tw".equals(local.getProperty("region")) && "20".equals(local.getProperty("page-size"))
                        && "hk".equals(snapshot.getProperty("region")) && "5".equals(snapshot.getProperty("page-size"))
                        && snapshot.keySet().equals(Set.of("region", "page-size", "format")),
                List.of(local.getProperty("region"), local.getProperty("page-size"), snapshot));

        var references = new Properties();
        references.load(new StringReader("""
                lesson.export.timeout=${lesson.shared.timeout}
                lesson.shared.timeout=900ms
                """));
        var restored = roundTrip(references);
        check("Properties 读取和保存后都保留占位符文本",
                "${lesson.shared.timeout}".equals(references.getProperty("lesson.export.timeout"))
                        && "${lesson.shared.timeout}".equals(restored.getProperty("lesson.export.timeout"))
                        && "900ms".equals(restored.getProperty("lesson.shared.timeout")),
                restored.getProperty("lesson.export.timeout"));
    }

    private static Properties roundTrip(Properties properties) throws IOException {
        var output = new StringWriter();
        properties.store(output, null);
        var loaded = new Properties();
        loaded.load(new StringReader(output.toString()));
        return loaded;
    }
}
