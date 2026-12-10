package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 Java 列表的固定大小、只读视图和快照。 */
public final class ListViewsLesson {
    private ListViewsLesson() {}

    public static void main(String[] args) {
        String[] array = {"Java", "Spring"};
        List<String> fixedSize = Arrays.asList(array);
        // asList 使用同一个数组存放元素，set 可以更新元素，但列表的长度固定。
        fixedSize.set(1, "JDBC");
        array[0] = "Java 25";
        check("固定大小的列表和底层数组相互可见", fixedSize.equals(List.of("Java 25", "JDBC")), fixedSize);
        try {
            fixedSize.add("AOP");
            throw new IllegalStateException("固定大小的列表应该拒绝增加元素");
        } catch (UnsupportedOperationException expected) {
            check("固定大小允许 set，仍拒绝 add", fixedSize.size() == 2, fixedSize);
        }

        // ArrayList 构造器复制出可编辑列表。只读包装视图会继续观察此列表，copyOf 则记录此时的数据。
        List<String> topics = new ArrayList<>(fixedSize);
        List<String> view = Collections.unmodifiableList(topics);
        List<String> snapshot = List.copyOf(topics);
        topics.add("AOP");
        check("原列表追加时只读视图跟随，快照仍只有原先两项",
                view.equals(List.of("Java 25", "JDBC", "AOP")) && snapshot.equals(List.of("Java 25", "JDBC"))
                        && fixedSize.size() == 2, List.of(view, snapshot));
        try {
            view.set(0, "错误写入");
            throw new IllegalStateException("只读视图应该拒绝 set");
        } catch (UnsupportedOperationException expected) {
            check("只读视图随源变化，但不能通过视图写入", topics.getFirst().equals("Java 25"), topics);
        }
    }
}
