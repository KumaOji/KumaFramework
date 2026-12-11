package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较多字段排序、整数溢出和 TreeSet 的判重规则。 */
public final class ComparatorLesson {
    private ComparatorLesson() {}

    private record Result(String learner, int score) {}

    public static void main(String[] args) {
        List<Result> input = List.of(new Result("Jo", 75), new Result("Lin", 90), new Result("Ada", 90));

        // 先按分数降序，同分按姓名升序。reversed 放在 thenComparing 后会把两个规则都反转。
        Comparator<Result> scoreDescending = Comparator.comparingInt(Result::score).reversed();
        Comparator<Result> ranking = scoreDescending.thenComparing(Result::learner);
        List<Result> sorted = new ArrayList<>(input);
        sorted.sort(scoreDescending);
        List<String> byScore = sorted.stream().map(Result::learner).toList();
        check("列表按分数稳定排序，保留两条同分记录及其相对顺序",
                byScore.equals(List.of("Lin", "Ada", "Jo")), byScore);

        sorted.sort(ranking);
        List<String> names = sorted.stream().map(Result::learner).toList();
        check("同分姓名升序，排名为 Ada、Lin、Jo", names.equals(List.of("Ada", "Lin", "Jo")), names);

        // TreeSet 通过比较结果为 0 判重。只比成绩会丢掉同分但不同姓名的记录。
        var scoreOnly = new TreeSet<>(scoreDescending);
        var allRanked = new TreeSet<>(ranking);
        scoreOnly.addAll(input);
        allRanked.addAll(input);
        check("按分数判重剩 2 项，纳入姓名后保留 3 项",
                scoreOnly.size() == 2 && allRanked.size() == 3, scoreOnly.size() + " / " + allRanked.size());

        var sameScore = new Result("Sam", 90);
        check("TreeSet 的 contains 也按比较器匹配，未插入的同分记录可以命中",
                scoreOnly.contains(sameScore) && scoreOnly.stream().noneMatch(sameScore::equals)
                        && !allRanked.contains(sameScore), scoreOnly);
        check("用未插入的同分记录删除时，按分数判重的集合会移除原来的 90 分记录",
                scoreOnly.remove(sameScore) && List.copyOf(scoreOnly).equals(List.of(input.getFirst())), scoreOnly);

        // 不能用 x - y 的正负比较所有 int。极值相减时溢出，可能得到相反的顺序。
        Comparator<Integer> subtract = (left, right) -> left - right;
        int wrong = subtract.compare(Integer.MAX_VALUE, -1);
        int right = Integer.compare(Integer.MAX_VALUE, -1);
        check("减法比较会溢出，Integer.compare 保持正确符号", wrong < 0 && right > 0, wrong + " / " + right);
    }
}
