package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 HashMap 里缺少键、映射为 null 和已有值时的更新行为。 */
public final class MapUpdatesLesson {
    private MapUpdatesLesson() {}

    public static void main(String[] args) {
        Map<String, Integer> stock = new HashMap<>();
        stock.put("book", 2);
        stock.put("pen", null);
        check("缺少键时读取默认值，映射为 null 时直接读到 null",
                Integer.valueOf(0).equals(stock.getOrDefault("paper", 0))
                        && stock.getOrDefault("pen", 0) == null && stock.containsKey("pen"),
                stock);

        List<String> loaded = new ArrayList<>();
        Function<String, Integer> loadStock = sku -> {
            loaded.add(sku);
            return 5;
        };
        stock.computeIfAbsent("book", loadStock);
        stock.computeIfAbsent("pen", loadStock);
        stock.computeIfAbsent("paper", loadStock);
        stock.computeIfAbsent("unknown", sku -> null);
        check("仅缺少值的商品需要加载，加载结果为 null 时不新增键",
                loaded.equals(List.of("pen", "paper"))
                        && stock.equals(Map.of("book", 2, "pen", 5, "paper", 5)),
                List.of(loaded, stock));

        stock.put("marker", null);
        stock.computeIfPresent("marker", (sku, count) -> 10);
        stock.computeIfPresent("paper", (sku, count) -> null);
        check("computeIfPresent 跳过 null 值，回调返回 null 时删除已有映射",
                stock.containsKey("marker") && stock.get("marker") == null && !stock.containsKey("paper"),
                stock);

        // merge 在缺值时直接放入增量，有值时才调用合并函数。
        stock.merge("marker", 3, Integer::sum);
        stock.merge("book", 3, Integer::sum);
        check("首次入库使用增量，后续入库累加，其他商品保持原值",
                stock.equals(Map.of("book", 5, "pen", 5, "marker", 3)), stock);

        var failure = new IllegalArgumentException("库存盘点失败");
        BiFunction<String, Integer, Integer> countStock = (sku, count) -> {
            throw failure;
        };
        for (String sku : List.of("book", "unknown")) {
            try {
                stock.compute(sku, countStock);
                throw new IllegalStateException("compute 应抛出盘点异常");
            } catch (IllegalArgumentException thrown) {
                check("compute 重新抛出回调异常（" + sku + "）", thrown == failure, thrown.getMessage());
            }
        }
        check("compute 回调抛异常后已有库存照旧，缺失键仍然缺失",
                stock.equals(Map.of("book", 5, "pen", 5, "marker", 3)), stock);
    }
}
