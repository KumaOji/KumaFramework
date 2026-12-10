package com.kuma.cloud.lab.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Exchanger;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 用 Exchanger 成对交接两个批次，观察缺少配对方时的超时。 */
public final class ExchangerLesson {
    private ExchangerLesson() {}

    public static void main(String[] args) throws Exception {
        var exchange = new Exchanger<List<String>>();
        boolean timedOut = false;
        try {
            exchange.exchange(List.of("无人接收"), 50, TimeUnit.MILLISECONDS);
        } catch (TimeoutException expected) {
            timedOut = true;
        }
        check("没有配对方时，限时交换以超时结束", timedOut, timedOut);

        workers(2, pool -> {
            var java = pool.submit(() -> completeAndSwap(exchange, "Java"));
            var spring = pool.submit(() -> completeAndSwap(exchange, "Spring"));
            List<String> receivedByJava = get(java);
            List<String> receivedBySpring = get(spring);
            check("超时后的交换器还能复用，双方各自读到对方写完的批次",
                    receivedByJava.equals(List.of("Spring", "已索引"))
                            && receivedBySpring.equals(List.of("Java", "已索引")),
                    List.of(receivedByJava, receivedBySpring));
        });
    }

    private static List<String> completeAndSwap(Exchanger<List<String>> exchange, String subject)
            throws InterruptedException, TimeoutException {
        List<String> outgoing = new ArrayList<>();
        outgoing.add(subject);
        outgoing.add("已索引");
        // 交换保证对方能看到移交前的写入。交接后只读取收到的批次。
        return exchange.exchange(outgoing, 5, TimeUnit.SECONDS);
    }
}
