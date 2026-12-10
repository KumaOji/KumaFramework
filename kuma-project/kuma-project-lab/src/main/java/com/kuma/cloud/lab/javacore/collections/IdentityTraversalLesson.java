package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照按值去重和按对象身份遍历带环的内存对象图。 */
public final class IdentityTraversalLesson {
    private IdentityTraversalLesson() {}

    private static final class LessonNode {
        private final String title;
        private final List<LessonNode> following = new ArrayList<>();

        LessonNode(String title) {
            this.title = title;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof LessonNode lesson && title.equals(lesson.title);
        }

        @Override
        public int hashCode() {
            return title.hashCode();
        }
    }

    public static void main(String[] args) {
        var start = new LessonNode("入口");
        var left = new LessonNode("练习");
        var right = new LessonNode("练习");
        var followUp = new LessonNode("续篇");
        start.following.addAll(List.of(left, right));
        left.following.add(start);
        right.following.add(followUp);

        // 两个练习标题相等，但它们是不同的对象，各自的后继节点也不同。
        List<String> byValue = walk(start, new HashSet<>());
        List<String> byReference = walk(start, Collections.newSetFromMap(new IdentityHashMap<>()));
        check("按值去重会跳过第二个练习，按对象身份遍历可以访问续篇并正确终止",
                left != right && left.equals(right) && byValue.equals(List.of("入口", "练习"))
                        && byReference.equals(List.of("入口", "练习", "练习", "续篇")), List.of(byValue, byReference));
    }

    private static List<String> walk(LessonNode start, Set<LessonNode> visited) {
        var pending = new ArrayDeque<LessonNode>();
        var titles = new ArrayList<String>();
        pending.add(start);
        while (!pending.isEmpty()) {
            LessonNode next = pending.removeFirst();
            // 在扩展后继之前记录已访问节点，遇到返回到入口的边时就不会再次扩展。
            if (visited.add(next)) {
                titles.add(next.title);
                pending.addAll(next.following);
            }
        }
        return titles;
    }
}
