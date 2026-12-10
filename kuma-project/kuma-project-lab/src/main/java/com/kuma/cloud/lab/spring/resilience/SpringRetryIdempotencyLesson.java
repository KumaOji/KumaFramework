package com.kuma.cloud.lab.spring.resilience;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.resilience.annotation.EnableResilientMethods;
import org.springframework.resilience.annotation.Retryable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 模拟存储成功但响应丢失，观察重试与业务幂等之间的关系。 */
public final class SpringRetryIdempotencyLesson {
    private SpringRetryIdempotencyLesson() {}

    public record Receipt(int sequence, String title) {}

    @EnableResilientMethods
    static class LessonBeans {
        @Bean
        Publisher publisher() {
            return new Publisher();
        }
    }

    public static class Publisher {
        private final List<Receipt> writes = new ArrayList<>();
        private final Map<String, Receipt> receiptsByKey = new HashMap<>();
        private final Set<String> firstReplyLost = new HashSet<>();

        @Retryable(includes = LostReply.class, maxRetries = 1, delay = 0)
        public Receipt publishWithoutDeduplication(String requestId, String title) {
            Receipt receipt = write(title);
            loseFirstReply(requestId);
            return receipt;
        }

        @Retryable(includes = LostReply.class, maxRetries = 1, delay = 0)
        public Receipt publishOnce(String key, String title) {
            // 相同请求携带同一个幂等键。重试或重新提交时可以复用已经保存的回执。
            // 实验在单线程内存中保存结果。多个服务实例需要共享存储，并以同一事务保存业务记录和幂等结果。
            Receipt receipt = receiptsByKey.computeIfAbsent(key, ignored -> write(title));
            if (!receipt.title().equals(title)) {
                throw new IllegalArgumentException("同一幂等键对应了不同标题");
            }
            loseFirstReply(key);
            return receipt;
        }

        public List<Receipt> writes() {
            return List.copyOf(writes);
        }

        private Receipt write(String title) {
            var receipt = new Receipt(writes.size() + 1, title);
            writes.add(receipt);
            return receipt;
        }

        private void loseFirstReply(String requestId) {
            // 受控故障发生在写入之后。调用者看到异常时，业务数据已经保存。
            if (firstReplyLost.add(requestId)) {
                throw new LostReply();
            }
        }
    }

    private static final class LostReply extends RuntimeException {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LessonBeans.class)) {
            Publisher publisher = context.getBean(Publisher.class);
            Receipt duplicated = publisher.publishWithoutDeduplication("request-1", "Java");
            check("首次已写入但响应丢失时，直接重试导致两条业务记录",
                    duplicated.sequence() == 2 && publisher.writes().equals(List.of(new Receipt(1, "Java"), duplicated)),
                    publisher.writes());

            Receipt original = publisher.publishOnce("request-2", "Spring");
            Receipt repeated = publisher.publishOnce("request-2", "Spring");
            check("同键同内容只写一条，重试和重复请求返回同一回执",
                    original.equals(new Receipt(3, "Spring")) && repeated.equals(original)
                            && publisher.writes().size() == 3, publisher.writes());

            try {
                publisher.publishOnce("request-2", "另一本书");
                throw new IllegalStateException("同键不同内容应该被拒绝");
            } catch (IllegalArgumentException expected) {
                check("重用同一键提交不同内容会被拒绝", publisher.writes().size() == 3, expected.getMessage());
            }
        }
    }
}
