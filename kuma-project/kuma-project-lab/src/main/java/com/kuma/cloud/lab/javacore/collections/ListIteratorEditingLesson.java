package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.ConcurrentModificationException;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 ListIterator 的游标、编辑规则和 ArrayList 的失效检测。 */
public final class ListIteratorEditingLesson {
    private ListIteratorEditingLesson() {}

    public static void main(String[] args) {
        var modules = new ArrayList<>(List.of("Java", "Spring", "JDBC"));
        var cursor = modules.listIterator(1);
        String forward = cursor.next();
        String backward = cursor.previous();
        check("前进再后退会读到同一元素，游标回到该元素前",
                forward.equals("Spring") && backward.equals(forward) && cursor.nextIndex() == 1,
                List.of(forward, backward, cursor.nextIndex()));

        cursor.set("Spring MVC");
        cursor.add("HTTP");
        check("set 修改上次返回的元素，add 在当前游标插入",
                modules.equals(List.of("Java", "HTTP", "Spring MVC", "JDBC")) && cursor.nextIndex() == 2,
                List.of(modules, cursor.nextIndex()));

        try {
            cursor.remove();
            throw new AssertionError("add 后必须先前进或后退才能移除");
        } catch (IllegalStateException expected) {
            String added = cursor.previous();
            cursor.remove();
            check("add 后重新取得元素，才可以用迭代器删除它",
                    added.equals("HTTP") && modules.equals(List.of("Java", "Spring MVC", "JDBC")), modules);
        }

        var stale = modules.listIterator();
        modules.add("缓存");
        try {
            stale.next();
            throw new IllegalStateException("本例的 ArrayList 迭代器应检测到外部结构修改");
        } catch (ConcurrentModificationException expected) {
            check("ArrayList 检测到本例的外部结构修改，新迭代器能够遍历改后的列表",
                    modules.listIterator().next().equals("Java") && modules.getLast().equals("缓存"), modules);
        }
    }
}
