package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Optional.or 按优先级合并可能缺失的课程标题。 */
public final class OptionalLookupLesson {
    private static final Map<String, String> DRAFTS = Map.of("java", "Java 25", "spring", " ");
    private static final Map<String, String> CATALOG = Map.of("java", "Java", "spring", "Spring 核心");
    private static final Map<String, String> ARCHIVE = Map.of("jdbc", "JDBC 旧版");

    private OptionalLookupLesson() {}

    public static void main(String[] args) {
        List<String> visited = new ArrayList<>();
        var javaTitle = resolveTitle("java", visited);
        check("草稿命中后跳过目录和归档",
                javaTitle.equals(Optional.of("Java 25")) && visited.equals(List.of("草稿")), List.of(javaTitle, visited));

        visited.clear();
        var springTitle = resolveTitle("spring", visited);
        check("草稿标题为空白时查目录，目录命中后跳过归档",
                springTitle.equals(Optional.of("Spring 核心")) && visited.equals(List.of("草稿", "目录")),
                List.of(springTitle, visited));

        visited.clear();
        var jdbcTitle = resolveTitle("jdbc", visited);
        check("只在前两处缺失时才查到归档中的标题",
                jdbcTitle.equals(Optional.of("JDBC 旧版")) && visited.equals(List.of("草稿", "目录", "归档")),
                List.of(jdbcTitle, visited));

        visited.clear();
        var missing = resolveTitle("unknown", visited);
        check("所有来源都未命中时保留空结果",
                missing.isEmpty() && visited.equals(List.of("草稿", "目录", "归档")), List.of(missing, visited));
    }

    private static Optional<String> resolveTitle(String key, List<String> visited) {
        // or 的 Supplier 自己也可以返回空值，后续来源仍有机会提供结果。
        return lookup(key, DRAFTS, "草稿", visited)
                .or(() -> lookup(key, CATALOG, "目录", visited))
                .or(() -> lookup(key, ARCHIVE, "归档", visited));
    }

    private static Optional<String> lookup(String key, Map<String, String> titles, String source, List<String> visited) {
        visited.add(source);
        return Optional.ofNullable(titles.get(key)).map(String::strip).filter(title -> !title.isEmpty());
    }
}
