package com.kuma.cloud.lab.spring.mvc;

import jakarta.annotation.PreDestroy;
import org.springframework.beans.factory.support.ScopeNotActiveException;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 观察请求范围的目标对象、注入它的单例，以及请求结束的销毁回调。 */
public final class SpringRequestScopeLesson {
    private static final String PATH = "/lesson/request-scope";

    private SpringRequestScopeLesson() {}

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(LessonConfig.class);
            context.refresh();

            var trace = context.getBean(LifetimeTrace.class);
            var controller = context.getBean(RequestController.class);
            check("单例控制器已创建，请求范围的目标尚未创建", trace.created == 0, trace.created);

            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            var first = mvc.perform(get(PATH)).andReturn().getResponse();
            check("第一个请求的两次调用共享同一目标，请求结束时销毁它",
                    first.getStatus() == 200 && "1:1,1:2".equals(first.getContentAsString())
                            && trace.destroyed.equals(List.of(1)), first.getContentAsString() + " / " + trace.destroyed);

            var second = mvc.perform(get(PATH)).andReturn().getResponse();
            check("第二个请求创建新目标，单例控制器持续复用",
                    second.getStatus() == 200 && "2:1,2:2".equals(second.getContentAsString())
                            && trace.created == 2 && trace.destroyed.equals(List.of(1, 2))
                            && context.getBean(RequestController.class) == controller,
                    second.getContentAsString() + " / " + trace.destroyed);

            boolean missingRequest = false;
            try {
                controller.visit();
            } catch (ScopeNotActiveException expected) {
                missingRequest = true;
            }
            check("离开 HTTP 请求后，代理无法从请求作用域取得目标", missingRequest, missingRequest);
        }
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class LessonConfig {
        @Bean
        LifetimeTrace lifetimeTrace() {
            return new LifetimeTrace();
        }

        @Bean
        @RequestScope
        RequestCounter requestCounter(LifetimeTrace trace) {
            return new RequestCounter(trace);
        }

        @Bean
        RequestController controller(RequestCounter counter) {
            return new RequestController(counter);
        }
    }

    @RestController
    static class RequestController {
        private final RequestCounter counter;

        RequestController(RequestCounter counter) {
            this.counter = counter;
        }

        @GetMapping(PATH)
        String visit() {
            return counter.next() + "," + counter.next();
        }
    }

    static class RequestCounter {
        private final LifetimeTrace trace;
        private final int id;
        private int calls;

        RequestCounter(LifetimeTrace trace) {
            this.trace = trace;
            this.id = ++trace.created;
        }

        String next() {
            return id + ":" + (++calls);
        }

        @PreDestroy
        void destroy() {
            trace.destroyed.add(id);
        }
    }

    static final class LifetimeTrace {
        private final List<Integer> destroyed = new ArrayList<>();
        private int created;
    }
}
