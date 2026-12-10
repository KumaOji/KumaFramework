package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用有限的枚举值练习 EnumSet 集合运算与 EnumMap 计数。 */
public final class EnumCollectionsLesson {
    private EnumCollectionsLesson() {}

    private enum Permission {
        READ, WRITE, PUBLISH
    }

    private enum Stage {
        DRAFT, REVIEW, PUBLISHED
    }

    public static void main(String[] args) {
        EnumSet<Permission> editor = EnumSet.of(Permission.READ, Permission.WRITE);
        // retainAll 会改变接收方。先复制现有权限，再计算和操作所需权限的交集。
        EnumSet<Permission> canUse = EnumSet.copyOf(editor);
        canUse.retainAll(EnumSet.of(Permission.WRITE, Permission.PUBLISH));
        check("交集只包含 WRITE，编辑者原有权限保留",
                canUse.equals(EnumSet.of(Permission.WRITE)) && editor.equals(EnumSet.of(Permission.READ, Permission.WRITE)),
                canUse + " / " + editor);

        // complementOf 以 Permission 中的所有枚举常量为全集。
        EnumSet<Permission> missing = EnumSet.complementOf(editor);
        check("全集减去已有权限后只缺 PUBLISH", missing.equals(EnumSet.of(Permission.PUBLISH)), missing);

        // EnumMap 只接受同一种枚举作为键。merge 首次插入 1，后续遇到同状态则累加。
        Map<Stage, Integer> counts = new EnumMap<>(Stage.class);
        for (Stage stage : List.of(Stage.REVIEW, Stage.DRAFT, Stage.REVIEW)) {
            counts.merge(stage, 1, Integer::sum);
        }
        check("按枚举声明顺序遍历，尚无条目的状态用 0 作为读取默认值",
                new ArrayList<>(counts.keySet()).equals(List.of(Stage.DRAFT, Stage.REVIEW))
                        && counts.get(Stage.DRAFT) == 1 && counts.get(Stage.REVIEW) == 2
                        && counts.getOrDefault(Stage.PUBLISHED, 0) == 0 && !counts.containsKey(Stage.PUBLISHED),
                counts);
    }
}
