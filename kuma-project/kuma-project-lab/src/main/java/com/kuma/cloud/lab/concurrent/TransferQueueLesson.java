package com.kuma.cloud.lab.concurrent;

import java.util.concurrent.LinkedTransferQueue;
import java.util.concurrent.TimeUnit;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.until;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照普通入队、立即交付和等待消费方确认后的交付。 */
public final class TransferQueueLesson {
    private TransferQueueLesson() {}

    public static void main(String[] args) throws Exception {
        var queue = new LinkedTransferQueue<String>();
        boolean handedOff = queue.tryTransfer("discarded");
        boolean offered = queue.offer("buffered");
        var buffered = queue.poll();
        check("没有等待者时 tryTransfer 不入队，offer 可暂存数据",
                !handedOff && offered && "buffered".equals(buffered) && queue.isEmpty(), buffered);

        workers(1, pool -> {
            var producer = pool.submit(() -> {
                queue.transfer("java");
                return "delivered";
            });
            until(() -> "java".equals(queue.peek()));
            check("数据已经等待在队列中，transfer 仍未返回",
                    !producer.isDone(), queue.peek());
            String received = queue.poll(5, TimeUnit.SECONDS);
            String delivery = get(producer);
            check("消费者取走数据后，transfer 才报告完成",
                    "java".equals(received) && "delivered".equals(delivery) && queue.isEmpty(),
                    received + " / " + delivery);

            var consumer = pool.submit(queue::take);
            until(queue::hasWaitingConsumer);
            boolean sent = queue.tryTransfer("spring");
            String direct = get(consumer);
            check("已有消费者在等待，tryTransfer 可以直接交付",
                    sent && "spring".equals(direct) && queue.isEmpty(), direct);
        });
    }
}
