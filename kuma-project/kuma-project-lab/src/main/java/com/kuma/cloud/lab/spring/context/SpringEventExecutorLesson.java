package com.kuma.cloud.lab.spring.context;

import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.event.SimpleApplicationEventMulticaster;
import org.springframework.context.support.AbstractApplicationContext;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.function.Consumer;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照同一广播中异步与同步监听器的执行线程和上下文。 */
public final class SpringEventExecutorLesson {
    private static final ScopedValue<String> REQUEST = ScopedValue.newInstance();

    private SpringEventExecutorLesson() {}

    private static final class LessonEvent extends ApplicationEvent {
        private final String requestId;

        LessonEvent(Object source, String requestId) {
            super(source);
            this.requestId = requestId;
        }
    }

    private record Listener(boolean async, Consumer<LessonEvent> handler) implements ApplicationListener<LessonEvent> {
        @Override
        public void onApplicationEvent(LessonEvent event) {
            handler.accept(event);
        }

        @Override
        public boolean supportsAsyncExecution() {
            return async;
        }
    }

    private record Observation(Thread thread, String binding, String requestId) {
        static Observation capture(LessonEvent event) {
            return new Observation(Thread.currentThread(), REQUEST.orElse("未绑定"), event.requestId);
        }
    }

    public static void main(String[] args) throws Exception {
        workers(1, executor -> {
            try (var context = new AnnotationConfigApplicationContext()) {
                context.registerBean(AbstractApplicationContext.APPLICATION_EVENT_MULTICASTER_BEAN_NAME,
                        SimpleApplicationEventMulticaster.class, () -> {
                            var multicaster = new SimpleApplicationEventMulticaster();
                            multicaster.setTaskExecutor(executor);
                            return multicaster;
                        });

                var synchronous = new CompletableFuture<Observation>();
                var asynchronous = new CompletableFuture<Observation>();
                var started = new CountDownLatch(1);
                var release = new CountDownLatch(1);
                context.addApplicationListener(new Listener(false,
                        event -> synchronous.complete(Observation.capture(event))));
                context.addApplicationListener(new Listener(true, event -> {
                    var observed = Observation.capture(event);
                    started.countDown();
                    try {
                        await(release);
                        asynchronous.complete(observed);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        asynchronous.completeExceptionally(interrupted);
                    }
                }));
                context.refresh();

                Thread publisher = Thread.currentThread();
                try {
                    ScopedValue.where(REQUEST, "request-42").call(() -> {
                        context.publishEvent(new LessonEvent(context, REQUEST.get()));
                        // 发布方保持绑定，直至工作线程完成上下文采样。
                        await(started);
                        var observed = synchronous.getNow(null);
                        check("发布返回时同步监听器已经完成，异步监听器仍在等待放行",
                                observed != null && observed.thread() == publisher && observed.binding().equals("request-42")
                                        && observed.requestId().equals("request-42") && !asynchronous.isDone(), observed);
                        return null;
                    });
                } finally {
                    release.countDown();
                }

                var observed = get(asynchronous);
                check("异步监听器使用工作线程，仍可从事件数据读取请求编号",
                        observed.thread() != publisher && observed.binding().equals("未绑定")
                                && observed.requestId().equals("request-42"), observed);
            }
        });
    }
}
