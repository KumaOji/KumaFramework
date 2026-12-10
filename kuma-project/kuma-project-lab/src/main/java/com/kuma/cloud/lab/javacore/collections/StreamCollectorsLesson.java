package com.kuma.cloud.lab.javacore.collections;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用订单条目练习 Collectors 的分组、聚合与重复键合并。 */
public final class StreamCollectorsLesson {
    private StreamCollectorsLesson() {}

    private record Line(String category, String sku, int units) {}

    public static void main(String[] args) {
        List<Line> lines = List.of(
                new Line("书籍", "java", 2), new Line("文具", "pen", 3), new Line("书籍", "java", 1));

        // groupingBy 按类别把行归到同一组。第二个 Collector 决定组内的汇总方式。
        Map<String, Long> lineCounts = lines.stream()
                .collect(Collectors.groupingBy(Line::category, Collectors.counting()));
        Map<String, Integer> categoryTotals = lines.stream()
                .collect(Collectors.groupingBy(Line::category, Collectors.summingInt(Line::units)));
        check("行数和数量分别汇总，书籍两行共三本",
                lineCounts.equals(Map.of("书籍", 2L, "文具", 1L))
                        && categoryTotals.equals(Map.of("书籍", 3, "文具", 3)),
                "书籍行数 " + lineCounts.get("书籍") + " / 数量 " + categoryTotals.get("书籍"));

        // toMap 的双参数重载要求键唯一。SKU java 在输入中出现两次，因此这里会失败。
        boolean duplicateRejected = false;
        try {
            lines.stream().collect(Collectors.toMap(Line::sku, Line::units));
        } catch (IllegalStateException expected) {
            duplicateRejected = true;
        }
        check("没有合并规则的 toMap 拒绝重复 SKU", duplicateRejected, duplicateRejected);

        // 按 SKU 汇总数量时重复键是合法输入。通过第三个参数明确合并规则。
        Map<String, Integer> skuTotals = lines.stream()
                .collect(Collectors.toMap(Line::sku, Line::units, Integer::sum));
        check("重复条目的数量相加", skuTotals.equals(Map.of("java", 3, "pen", 3)), skuTotals);

        // partitioningBy 总是产生 true 和 false 两个分区。即使全都匹配，未命中的分区仍在。
        Map<Boolean, List<Line>> byQuantity = lines.stream().collect(Collectors.partitioningBy(line -> line.units() > 0));
        check("布尔分区保留空的另一侧",
                byQuantity.get(true).equals(lines) && byQuantity.get(false).isEmpty(), byQuantity.keySet());

        Map<String, Long> filteredBeforeGrouping = lines.stream()
                .filter(line -> line.units() < 3)
                .collect(Collectors.groupingBy(Line::category, Collectors.counting()));
        Map<String, Long> filteredInGroups = lines.stream()
                .collect(Collectors.groupingBy(Line::category,
                        Collectors.filtering(line -> line.units() < 3, Collectors.counting())));
        check("先过滤会遗漏没有匹配条目的类别，组内过滤仍保留零计数",
                filteredBeforeGrouping.equals(Map.of("书籍", 2L))
                        && filteredInGroups.equals(Map.of("书籍", 2L, "文具", 0L)),
                List.of(filteredBeforeGrouping, filteredInGroups));
    }
}
