package com.kuma.cloud.lab.javacore.collections;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.SequencedMap;
import java.util.TreeMap;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 SequencedMap 的端点条目快照和可写反向视图。 */
public final class SequencedMapLesson {
    private SequencedMapLesson() {}

    public static void main(String[] args) {
        SequencedMap<String, Integer> courses = new LinkedHashMap<>();
        courses.put("java", 25);
        courses.put("spring", 7);
        courses.putFirst("spring", 7);
        var first = courses.firstEntry();

        var reversed = courses.reversed();
        reversed.putFirst("jdbc", 1);
        var forwardKeys = List.copyOf(courses.sequencedKeySet());
        var backwardKeys = List.copyOf(reversed.sequencedKeySet());
        check("从反向视图的头部插入，条目出现在原映射的尾部",
                forwardKeys.equals(List.of("spring", "java", "jdbc"))
                        && backwardKeys.equals(List.of("jdbc", "java", "spring")),
                List.of(forwardKeys, backwardKeys));

        courses.putFirst("spring", 8);
        boolean readOnly = false;
        try {
            first.setValue(9);
        } catch (UnsupportedOperationException expected) {
            readOnly = true;
        }
        check("firstEntry 返回当时的条目快照，原映射修改后快照仍保留旧值",
                readOnly && Map.entry("spring", 7).equals(first) && Map.entry("spring", 8).equals(courses.firstEntry()),
                List.of(first, courses.firstEntry()));

        var removed = reversed.pollFirstEntry();
        var remaining = List.copyOf(courses.sequencedKeySet());
        check("移除反向视图的首项会同步移除原映射的末项",
                Map.entry("jdbc", 1).equals(removed) && remaining.equals(List.of("spring", "java")), remaining);

        SequencedMap<String, Integer> sorted = new TreeMap<>(courses);
        boolean fixedByComparator = false;
        try {
            sorted.putFirst("jdbc", 1);
        } catch (UnsupportedOperationException expected) {
            fixedByComparator = true;
        }
        check("TreeMap 的顺序由比较规则决定，拒绝显式放到头部",
                fixedByComparator && List.copyOf(sorted.sequencedKeySet()).equals(List.of("java", "spring")), sorted);
    }
}
