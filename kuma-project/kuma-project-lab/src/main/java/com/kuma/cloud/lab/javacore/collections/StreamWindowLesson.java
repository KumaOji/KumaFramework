package com.kuma.cloud.lab.javacore.collections;

import java.util.List;
import java.util.stream.Gatherers;
import java.util.stream.Stream;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用课程时长比较滑动窗口和互不重叠的固定分组。 */
public final class StreamWindowLesson {
    private StreamWindowLesson() {}

    public static void main(String[] args) {
        List<Integer> minutes = List.of(10, 20, 30, 25, 35);
        var sliding = minutes.stream().gather(Gatherers.windowSliding(3)).toList();
        var fixed = minutes.stream().gather(Gatherers.windowFixed(3)).toList();
        check("滑动窗口每次前进一个位置，固定窗口在末尾保留不足三项的一组",
                sliding.equals(List.of(List.of(10, 20, 30), List.of(20, 30, 25), List.of(30, 25, 35)))
                        && fixed.equals(List.of(List.of(10, 20, 30), List.of(25, 35))),
                sliding + " / " + fixed);

        // gather 是中间操作，窗口可以直接传给后续的 map。
        var movingAverages = minutes.stream().gather(Gatherers.windowSliding(3))
                .map(window -> window.stream().mapToInt(Integer::intValue).average().orElseThrow())
                .toList();
        check("最近三节课的平均时长依次为 20、25、30",
                movingAverages.equals(List.of(20.0, 25.0, 30.0)), movingAverages);

        // 输入不足以凑成第一个完整窗口时，会发出一个短窗口。空输入则没有窗口。
        var shortInput = Stream.of(10, 20).gather(Gatherers.windowSliding(3)).toList();
        var emptyInput = Stream.<Integer>empty().gather(Gatherers.windowSliding(3)).toList();
        check("不足三项保留一个短窗口，空输入没有窗口",
                shortInput.equals(List.of(List.of(10, 20))) && emptyInput.isEmpty(), shortInput + " / " + emptyInput);
    }
}
