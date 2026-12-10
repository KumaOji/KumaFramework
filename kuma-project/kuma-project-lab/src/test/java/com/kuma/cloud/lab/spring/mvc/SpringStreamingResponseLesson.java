package com.kuma.cloud.lab.spring.mvc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.AsyncSupportConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 观察 StreamingResponseBody 的后台写出和异步完成。 */
public final class SpringStreamingResponseLesson {
    private static final String PATH = "/lesson/export";
    private static final String FIRST = "Java\n";
    private static final String SECOND = "Spring\n";

    private SpringStreamingResponseLesson() {}

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(LessonConfig.class);
            context.refresh();
            var trace = context.getBean(StreamTrace.class);
            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            var pending = mvc.perform(get(PATH)).andReturn();
            try {
                await(trace.firstFlushed);
                check("异步任务写出并刷新第一段，此时第二段仍在等待",
                        pending.getRequest().isAsyncStarted()
                                && trace.writer != Thread.currentThread()
                                && trace.writer.getName().startsWith("lesson-stream-")
                                && FIRST.equals(pending.getResponse().getContentAsString()),
                        pending.getResponse().getContentAsString().strip());
            } finally {
                trace.continueWriting.countDown();
            }

            var finished = mvc.perform(asyncDispatch(pending)).andReturn().getResponse();
            check("异步写出完成后，响应按顺序包含两段正文",
                    finished.getStatus() == 200 && (FIRST + SECOND).equals(finished.getContentAsString()),
                    finished.getContentAsString().lines().toList());
        }
    }

    @Configuration
    @EnableWebMvc
    static class LessonConfig implements WebMvcConfigurer {
        @Bean
        ThreadPoolTaskExecutor streamExecutor() {
            var executor = new ThreadPoolTaskExecutor();
            executor.setCorePoolSize(1);
            executor.setMaxPoolSize(1);
            executor.setQueueCapacity(1);
            executor.setThreadNamePrefix("lesson-stream-");
            return executor;
        }

        @Override
        public void configureAsyncSupport(AsyncSupportConfigurer configurer) {
            configurer.setTaskExecutor(streamExecutor()).setDefaultTimeout(5_000L);
        }

        @Bean
        StreamTrace trace() {
            return new StreamTrace();
        }

        @Bean
        ExportController controller(StreamTrace trace) {
            return new ExportController(trace);
        }
    }

    static final class StreamTrace {
        private final CountDownLatch firstFlushed = new CountDownLatch(1);
        private final CountDownLatch continueWriting = new CountDownLatch(1);
        private Thread writer;
    }

    @RestController
    static class ExportController {
        private final StreamTrace trace;

        ExportController(StreamTrace trace) {
            this.trace = trace;
        }

        @GetMapping(path = PATH, produces = "text/plain;charset=UTF-8")
        StreamingResponseBody export() {
            return output -> {
                trace.writer = Thread.currentThread();
                output.write(FIRST.getBytes(UTF_8));
                output.flush();
                trace.firstFlushed.countDown();

                try {
                    await(trace.continueWriting);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw new IOException("流式写出被中断", interrupted);
                }
                output.write(SECOND.getBytes(UTF_8));
            };
        }
    }
}
