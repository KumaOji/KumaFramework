package com.kuma.cloud.lab.javacore.collections;

import java.util.BitSet;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用连续的课号练习位集合的计数、区间和交并运算。 */
public final class BitSetLesson {
    private BitSetLesson() {}

    public static void main(String[] args) {
        var required = new BitSet();
        required.set(1, 6);
        var completed = new BitSet();
        completed.set(1);
        completed.set(3);
        completed.set(5);

        // 区间 set(from, to) 包含起点，排除终点。cardinality 统计置位数，length 则是最高置位下标加一。
        check("五节必修课完成了三节，最高完成课号是 5",
                required.cardinality() == 5 && !required.get(6) && completed.cardinality() == 3 && completed.length() == 6,
                List.of(required.cardinality(), completed.cardinality(), completed.length()));

        // andNot 在接收对象上执行差集。先复制必修集合，避免把原计划改成未完成列表。
        var missing = (BitSet) required.clone();
        missing.andNot(completed);
        check("还缺第 2 和第 4 课，原计划仍保留五节",
                missing.stream().boxed().toList().equals(List.of(2, 4)) && required.cardinality() == 5, missing);

        // or 合并另一个批次，重复置位会合并成一位。nextClearBit 可以查到第一个未置位的课号。
        var batch = new BitSet();
        batch.set(3);
        batch.set(4);
        completed.or(batch);
        check("加入第二批完成记录后共有四节，第一个空位是 2",
                completed.cardinality() == 4 && completed.nextClearBit(1) == 2, completed);
    }
}
