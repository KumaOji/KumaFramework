package com.kuma.cloud.lab.javacore.basics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习 List、Set 和 Map 的创建、读写、遍历和排序。 */
public final class CollectionLesson {
    private CollectionLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 集合：List、Set 和 Map ---");

        // List 保留元素顺序，允许重复。ArrayList 是可增删的实现，<String> 指定元素类型。
        List<String> subjects = new ArrayList<>();
        subjects.add("Java");
        subjects.add("Java");
        subjects.add("SQL");
        check("List 按下标读取并保留重复项",
                subjects.get(0).equals("Java") && subjects.get(1).equals("Java"), subjects);

        subjects.set(1, "Git"); // 替换第二个元素。
        subjects.remove("SQL"); // 删除匹配的元素。
        check("List 替换与删除", subjects.equals(List.of("Java", "Git")), subjects);

        // 对 List<Integer>，remove(1) 选择下标重载。要删除数值 1，传 Integer 对象。
        List<Integer> numbers = new ArrayList<>(List.of(3, 2, 1, 2));
        int removed = numbers.remove(1);
        check("remove(int) 删除下标 1，剩下三个元素",
                removed == 2 && numbers.equals(List.of(3, 1, 2)), numbers);
        boolean removedByValue = numbers.remove(Integer.valueOf(1));
        check("remove(Object) 删除值为 1 的元素",
                removedByValue && numbers.equals(List.of(3, 2)), numbers);

        // Set 用于保存唯一元素。HashSet 的迭代顺序没有保证。
        Set<String> seen = new HashSet<>();
        boolean firstAdd = seen.add("Java");
        boolean repeatedAdd = seen.add("Java");
        seen.add("SQL");
        check("Set 拒绝重复加入", firstAdd && !repeatedAdd && seen.contains("SQL") && seen.size() == 2, seen.size());

        // Map 的每个键对应一个值。<String, Integer> 分别指定键和值的类型。
        Map<String, Integer> scores = new HashMap<>();
        scores.put("Ada", 80);
        scores.put("Lin", 90);
        Integer oldScore = scores.put("Ada", 85); // 同一个键再次 put 时，会返回旧值。
        check("Map 按键读取并替换旧值",
                oldScore.equals(80) && scores.get("Ada").equals(85) && scores.getOrDefault("Sam", 0) == 0,
                scores.get("Ada"));

        // entrySet 让一轮循环同时拿到键和值。求总和时，遍历顺序不影响结果。
        int total = 0;
        for (Map.Entry<String, Integer> entry : scores.entrySet()) {
            System.out.println(entry.getKey() + " 的分数是 " + entry.getValue());
            total += entry.getValue();
        }
        check("遍历 Map 的键值对", total == 175, total);

        // ArrayList 的迭代器允许移除刚访问的元素。遍历中直接调用列表的 remove 会使迭代器失效。
        List<Integer> passingScores = new ArrayList<>(List.of(90, 50, 70, 90));
        Iterator<Integer> iterator = passingScores.iterator();
        while (iterator.hasNext()) {
            int score = iterator.next();
            if (score < 60) {
                iterator.remove();
            }
        }
        check("用迭代器删掉不及格分数", passingScores.equals(List.of(90, 70, 90)), passingScores);

        // sort 就地修改列表。List.of 创建的列表不支持排序，要先复制到可变 ArrayList。
        List<Integer> sorted = new ArrayList<>(passingScores);
        sorted.sort(Comparator.naturalOrder());
        check("自然顺序从小到大，原列表保持顺序",
                sorted.equals(List.of(70, 90, 90)) && passingScores.equals(List.of(90, 70, 90)), sorted);
        sorted.sort(Comparator.reverseOrder());
        check("反向排序从大到小，重复分数仍保留", sorted.equals(List.of(90, 90, 70)), sorted);
    }
}
