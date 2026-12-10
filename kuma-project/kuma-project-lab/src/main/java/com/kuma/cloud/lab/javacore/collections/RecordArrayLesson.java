package com.kuma.cloud.lab.javacore.collections;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照数组组件的默认相等性、内容比较和防御性复制。 */
public final class RecordArrayLesson {
    private RecordArrayLesson() {}

    private record RawScores(int[] values) {}

    private record ScoreSnapshot(int[] values) {
        private ScoreSnapshot {
            values = values.clone();
        }

        @Override
        public int[] values() {
            return values.clone();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof ScoreSnapshot snapshot && Arrays.equals(values, snapshot.values);
        }

        @Override
        public int hashCode() {
            return Arrays.hashCode(values);
        }
    }

    public static void main(String[] args) {
        int[] input = {80, 90};
        var raw = new RawScores(input);
        var sameContent = new RawScores(new int[]{80, 90});
        // record 的 equals 会比较数组组件，普通数组的 equals 按引用相等判断。
        check("不同数组内容相同，使用默认 equals 的 record 仍不相等",
                Arrays.equals(raw.values(), sameContent.values()) && !raw.equals(sameContent), Arrays.toString(raw.values()));

        var snapshot = new ScoreSnapshot(input);
        var equalSnapshot = new ScoreSnapshot(new int[]{80, 90});
        var distinctScores = new HashSet<>(List.of(snapshot, equalSnapshot));
        check("自定义 equals 和 hashCode 按数组内容比较，集合只留一项",
                snapshot.equals(equalSnapshot) && snapshot.hashCode() == equalSnapshot.hashCode() && distinctScores.size() == 1,
                distinctScores.size());

        // 构造和访问都要复制。只复制构造实参，调用方仍可通过访问器返回的原数组修改 record 内部。
        input[0] = 0;
        int[] returned = snapshot.values();
        returned[1] = 0;
        check("修改传入数组和访问器结果后，快照内容及哈希查找保持稳定",
                raw.values()[0] == 0 && Arrays.equals(snapshot.values(), new int[]{80, 90})
                        && distinctScores.contains(equalSnapshot), Arrays.toString(snapshot.values()));
    }
}
