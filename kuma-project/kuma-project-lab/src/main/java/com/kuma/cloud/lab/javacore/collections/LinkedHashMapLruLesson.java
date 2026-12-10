package com.kuma.cloud.lab.javacore.collections;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用访问顺序演示一个单线程的最近最少使用淘汰策略。 */
public final class LinkedHashMapLruLesson {
    private LinkedHashMapLruLesson() {}

    private static final class LessonCache extends LinkedHashMap<String, Integer> {
        private final int capacity;

        LessonCache(int capacity) {
            // 最后一个参数启用访问顺序，迭代从最久未访问的条目开始。
            super(capacity, 0.75f, true);
            this.capacity = capacity;
        }

        @Override
        protected boolean removeEldestEntry(Map.Entry<String, Integer> eldest) {
            // size 已包含新加入的条目。大于容量时才淘汰队首条目。
            return size() > capacity;
        }
    }

    public static void main(String[] args) {
        var insertionOrder = new LinkedHashMap<String, Integer>();
        var cache = new LessonCache(2);
        for (Map<String, Integer> map : List.of(insertionOrder, cache)) {
            map.put("Java", 42);
            map.put("Spring", 66);
            map.get("Java");
        }
        check("同样读取 Java，只有访问顺序映射改变迭代顺序",
                List.copyOf(insertionOrder.keySet()).equals(List.of("Java", "Spring"))
                        && List.copyOf(cache.keySet()).equals(List.of("Spring", "Java")),
                List.of(insertionOrder.keySet(), cache.keySet()));

        // containsKey 可查看条目是否存在，但不会刷新访问顺序；所以下次插入仍淘汰 Spring。
        boolean stored = cache.containsKey("Spring");
        cache.put("SQL", 30);
        check("超过容量后淘汰最久未读取的 Spring，保留 Java 和 SQL",
                stored && !cache.containsKey("Spring") && List.copyOf(cache.keySet()).equals(List.of("Java", "SQL")),
                cache.keySet());
    }
}
