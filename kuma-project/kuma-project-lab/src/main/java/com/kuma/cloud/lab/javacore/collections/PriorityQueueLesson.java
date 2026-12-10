package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.PriorityQueue;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用课程任务练习按优先级出队、同级顺序和空队列行为。 */
public final class PriorityQueueLesson {
    private PriorityQueueLesson() {}

    private record Task(String title, int priority, long sequence) {}

    public static void main(String[] args) {
        // PriorityQueue 的队首按 Comparator 选择。优先级较大先出队，同级按入队序号处理。
        Comparator<Task> nextFirst = Comparator.comparingInt(Task::priority).reversed().thenComparingLong(Task::sequence);
        var queue = new PriorityQueue<>(nextFirst);
        queue.offer(new Task("阅读", 1, 1));
        queue.offer(new Task("修复编译", 3, 2));
        queue.offer(new Task("补充说明", 2, 3));
        queue.offer(new Task("补跑测试", 3, 4));

        check("peek 查看最急的任务，队列没有删除元素",
                queue.peek().title().equals("修复编译") && queue.size() == 4, queue.peek().title());

        // 直接 for-each 读堆内部顺序，无法保证按优先级。对副本反复 poll 才能得到按队首出队的顺序。
        var copy = new PriorityQueue<>(queue);
        List<String> executionOrder = new ArrayList<>();
        Task next;
        while ((next = copy.poll()) != null) {
            executionOrder.add(next.title());
        }
        check("最急任务先执行，同级按进入顺序，原队列仍保留四项",
                executionOrder.equals(List.of("修复编译", "补跑测试", "补充说明", "阅读")) && queue.size() == 4,
                executionOrder);

        // poll 和 peek 在空队列时返回 null。element 适合把空队列视为错误的调用方。
        try {
            copy.element();
            throw new IllegalStateException("空队列没有队首");
        } catch (NoSuchElementException expected) {
            check("空队列的 peek 返回 null，element 抛异常", copy.peek() == null, expected.getClass().getSimpleName());
        }
    }
}
