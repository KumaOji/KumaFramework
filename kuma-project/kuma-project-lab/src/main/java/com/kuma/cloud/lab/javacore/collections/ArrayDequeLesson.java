package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 ArrayDeque 的 FIFO 队列和 LIFO 栈用法。 */
public final class ArrayDequeLesson {
    private ArrayDequeLesson() {}

    public static void main(String[] args) {
        Deque<String> queue = new ArrayDeque<>();
        // 从尾部加入，从头部取出。先加入的任务先处理。
        queue.offerLast("上传");
        queue.offerLast("转换");
        queue.offerLast("归档");
        String first = queue.pollFirst();
        String second = queue.pollFirst();
        String third = queue.pollFirst();
        check("队列按进入顺序处理任务，取空时 pollFirst 返回 null",
                List.of(first, second, third).equals(List.of("上传", "转换", "归档")) && queue.pollFirst() == null,
                List.of(first, second, third));

        Deque<String> undo = new ArrayDeque<>();
        // 用 push 和 pop 操作同一端，最后发生的修改最先撤销。
        undo.push("改标题");
        undo.push("加作者");
        String preview = undo.peek();
        String undoneFirst = undo.pop();
        String undoneSecond = undo.pop();
        check("栈先撤销最近一次修改，peek 只查看栈顶",
                "加作者".equals(preview) && "加作者".equals(undoneFirst) && "改标题".equals(undoneSecond),
                List.of(undoneFirst, undoneSecond));

        // ArrayDeque 保留 null 表示没有元素。要区分未知内容，应使用其他显式表示，而不是插入 null。
        try {
            queue.offerLast(null);
            throw new IllegalStateException("ArrayDeque 应该拒绝插入 null");
        } catch (NullPointerException expected) {
            check("null 不是 ArrayDeque 的有效元素", queue.isEmpty(), expected.getClass().getSimpleName());
        }
    }
}
