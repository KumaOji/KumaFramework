package com.kuma.cloud.lab.javacore.collections;

import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用课表练习 TreeMap 边界查询、区间视图与快照。 */
public final class NavigableMapLesson {
    private NavigableMapLesson() {}

    public static void main(String[] args) {
        LocalTime nine = LocalTime.of(9, 0);
        LocalTime ten = LocalTime.of(10, 0);
        LocalTime eleven = LocalTime.of(11, 0);
        NavigableMap<LocalTime, String> schedule = new TreeMap<>();
        schedule.putAll(Map.of(nine, "Java", ten, "Spring", eleven, "JDBC"));

        // floor 和 ceiling 允许刚好命中键，lower 和 higher 则查询严格的小于或大于。
        check("10 点恰好有 Spring，前后两节分别是 Java 和 JDBC",
                schedule.floorEntry(ten).getValue().equals("Spring")
                        && schedule.ceilingKey(ten).equals(ten) && schedule.lowerKey(ten).equals(nine)
                        && schedule.higherKey(ten).equals(eleven) && schedule.higherKey(eleven) == null,
                List.of(schedule.lowerKey(ten), schedule.floorKey(ten), schedule.higherKey(ten)));

        // 相邻时间段可以统一用左闭右开区间，避免 11 点的课程同时出现在两个区间。
        NavigableMap<LocalTime, String> morning = schedule.subMap(nine, true, eleven, false);
        check("区间包含 9 点和 10 点，排除 11 点",
                new ArrayList<>(morning.keySet()).equals(List.of(nine, ten)), morning);

        // subMap 返回共享视图，put 会回写原课表。需要留存当时的记录时，再创建独立的 TreeMap。
        var snapshot = new TreeMap<>(morning);
        LocalTime halfPastNine = LocalTime.of(9, 30);
        morning.put(halfPastNine, "复习");
        check("视图和原课表能看到新增课程，快照仍只有两节",
                "复习".equals(schedule.get(halfPastNine)) && !snapshot.containsKey(halfPastNine),
                List.of(morning.keySet(), snapshot.keySet()));
        try {
            morning.put(eleven, "越界课程");
            throw new IllegalStateException("右端点被排除，区间视图应该拒绝写入");
        } catch (IllegalArgumentException expected) {
            check("通过视图写入越界键会失败，原来的 11 点课程仍在",
                    "JDBC".equals(schedule.get(eleven)), schedule.get(eleven));
        }
    }
}
