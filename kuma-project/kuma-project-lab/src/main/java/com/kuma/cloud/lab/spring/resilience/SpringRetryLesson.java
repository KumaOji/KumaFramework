package com.kuma.cloud.lab.spring.resilience;

import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.core.retry.RetryException;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.resilience.retry.MethodRetryEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照暂时失败、重试耗尽和不会重试的参数错误。 */
public final class SpringRetryLesson {
    private SpringRetryLesson() {}

    @EnableResilientMethods
    static class LessonBeans {
        @Bean
        CatalogReader catalogReader() {
            return new CatalogReader();
        }
    }

    public static class CatalogReader {
        private final Map<String, Integer> attempts = new HashMap<>();

        // maxRetries 只计算首次调用之后的重试。实验用 0 延迟和固定输入验证次数。
        @Retryable(includes = TemporaryFailure.class, maxRetries = 2, delay = 0)
        public String lookup(String id, int failuresBeforeSuccess) {
            return read(id, failuresBeforeSuccess);
        }

        @Retryable(includes = TemporaryFailure.class, maxRetries = 2, delay = 0)
        public String lookupFromFuture(String id) {
            try {
                return read(id, 1);
            } catch (TemporaryFailure failure) {
                // 模拟读取异步结果时由 join 抛出的包装异常。
                return CompletableFuture.<String>failedFuture(failure).join();
            }
        }

        private String read(String id, int failuresBeforeSuccess) {
            int attempt = attempts.merge(id, 1, Integer::sum);
            if (id.isBlank()) {
                throw new IllegalArgumentException("书目编号不能为空");
            }
            if (attempt <= failuresBeforeSuccess) {
                throw new TemporaryFailure("第 " + attempt + " 次读取失败");
            }
            return "书目 " + id;
        }

        public int attemptsFor(String id) {
            return attempts.getOrDefault(id, 0);
        }
    }

    private static final class TemporaryFailure extends RuntimeException {
        TemporaryFailure(String message) {
            super(message);
        }
    }

    public static void main(String[] args) {
        List<MethodRetryEvent> failures = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.addApplicationListener(new ApplicationListener<MethodRetryEvent>() {
                @Override
                public void onApplicationEvent(MethodRetryEvent event) {
                    failures.add(event);
                }
            });
            context.register(LessonBeans.class);
            context.refresh();
            var reader = context.getBean(CatalogReader.class);
            String title = reader.lookup("java", 2);
            check("两次暂时失败后第 3 次成功", title.equals("书目 java") && reader.attemptsFor("java") == 3, title);
            var recoveredMessages = failureMessages(failures);
            check("即使最终成功，重试事件仍记录前两次失败",
                    recoveredMessages.equals(List.of("第 1 次读取失败", "第 2 次读取失败")), recoveredMessages);
            failures.clear();

            // 重试耗尽时保留最后一次异常。调用方仍要决定如何向上层报告失败。
            try {
                reader.lookup("spring", 3);
                throw new IllegalStateException("三次失败应该耗尽重试");
            } catch (TemporaryFailure expected) {
                check("耗尽重试后抛出第 3 次读取失败", reader.attemptsFor("spring") == 3
                        && "第 3 次读取失败".equals(expected.getMessage()), expected.getMessage());
                var attemptEvents = failures.stream().filter(event -> !event.isRetryAborted()).toList();
                var exhaustedMessages = failureMessages(attemptEvents);
                var terminal = failures.getLast();
                check("重试耗尽时额外发布终止事件，调用方收到最后一个业务异常",
                        exhaustedMessages.equals(List.of("第 1 次读取失败", "第 2 次读取失败", "第 3 次读取失败"))
                                && failures.size() == 4 && attemptEvents.getLast().getFailure() == expected
                                && terminal.isRetryAborted() && terminal.getFailure() instanceof RetryException exhausted
                                && exhausted.getCause() == expected,
                        List.of(exhaustedMessages, terminal.getFailure()));
            }
            failures.clear();

            String futureTitle = reader.lookupFromFuture("jdbc");
            check("includes 匹配 CompletionException 内的暂时失败，第二次读取成功",
                    "书目 jdbc".equals(futureTitle) && reader.attemptsFor("jdbc") == 2 && failures.size() == 1
                            && failures.getFirst().getFailure() instanceof CompletionException wrapper
                            && wrapper.getCause() instanceof TemporaryFailure,
                    List.of(futureTitle, failures));

            // 限定可重试的异常。错误入参重试也不会改变结果，因此只调用一次。
            try {
                reader.lookup("", 0);
                throw new IllegalStateException("空编号应该被拒绝");
            } catch (IllegalArgumentException expected) {
                check("错误入参不重试", reader.attemptsFor("") == 1, reader.attemptsFor(""));
            }
        }
    }

    private static List<String> failureMessages(List<MethodRetryEvent> events) {
        return events.stream().map(event -> event.getFailure().getMessage()).toList();
    }
}
