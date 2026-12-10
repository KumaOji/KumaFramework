package com.kuma.cloud.lab.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Flow;
import java.util.concurrent.SubmissionPublisher;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 SubmissionPublisher 如何按订阅需求交付数据，以及关闭后何时完成。 */
public final class FlowDemandLesson {
    private FlowDemandLesson() {}

    public static void main(String[] args) {
        // 用直接执行器固定回调时机，便于在每次操作结束后观察需求和交付。
        var subscriber = new LessonSubscriber();
        try (var publisher = new SubmissionPublisher<String>(Runnable::run, 8)) {
            publisher.subscribe(subscriber);
            publisher.submit("Java");
            publisher.submit("Spring");
            check("订阅后未请求数据，两条记录仍在缓冲区",
                    subscriber.received.isEmpty() && !subscriber.completed, subscriber.received);

            subscriber.subscription.request(1);
            check("请求一条只会交付第一条", subscriber.received.equals(List.of("Java")), subscriber.received);

            publisher.close();
            check("发布器已经关闭，订阅仍等待交付缓冲区中的第二条",
                    publisher.isClosed() && !subscriber.completed && subscriber.received.equals(List.of("Java")),
                    subscriber.received);

            subscriber.subscription.request(1);
            check("剩余需求到达后，按顺序交付并完成订阅",
                    subscriber.received.equals(List.of("Java", "Spring")) && subscriber.completed
                            && subscriber.failure == null, subscriber.received);
        }
    }

    private static final class LessonSubscriber implements Flow.Subscriber<String> {
        private final List<String> received = new ArrayList<>();
        private Flow.Subscription subscription;
        private boolean completed;
        private Throwable failure;

        @Override
        public void onSubscribe(Flow.Subscription subscription) {
            this.subscription = subscription;
        }

        @Override
        public void onNext(String item) {
            received.add(item);
        }

        @Override
        public void onError(Throwable error) {
            failure = error;
        }

        @Override
        public void onComplete() {
            completed = true;
        }
    }
}
