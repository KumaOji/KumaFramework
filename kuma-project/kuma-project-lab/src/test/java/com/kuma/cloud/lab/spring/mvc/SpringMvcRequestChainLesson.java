package com.kuma.cloud.lab.spring.mvc;

import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.jetbrains.annotations.Nullable;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.ModelAndView;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 观察 Servlet Filter 和 MVC 拦截器的回调顺序。 */
public final class SpringMvcRequestChainLesson {
    private static final String PATH = "/lesson/chain";
    private static final String SKIP_HEADER = "X-Lesson-Skip";

    private SpringMvcRequestChainLesson() {}

    @RestController
    record LessonController(List<String> steps) {
        @GetMapping(PATH)
        String handle() {
            steps.add("controller");
            return "done";
        }
    }

    private record TraceInterceptor(String name, List<String> steps, boolean canSkip) implements HandlerInterceptor {
        @Override
        public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
            steps.add(name + "-pre");
            // 此开关是演示用的业务跳过条件。返回 false 时由当前拦截器生成响应。
            if (canSkip && "true".equals(request.getHeader(SKIP_HEADER))) {
                response.setStatus(HttpServletResponse.SC_NO_CONTENT);
                return false;
            }
            return true;
        }

        @Override
        public void postHandle(HttpServletRequest request, HttpServletResponse response,
                               Object handler, @Nullable ModelAndView view) {
            steps.add(name + "-post");
        }

        @Override
        public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                    Object handler, @Nullable Exception failure) {
            steps.add(name + "-complete");
        }
    }

    public static void main(String[] args) throws Exception {
        List<String> steps = new ArrayList<>();
        Filter outerFilter = (request, response, chain) -> {
            steps.add("filter-in");
            try {
                chain.doFilter(request, response);
            } finally {
                steps.add("filter-out");
            }
        };
        var mvc = MockMvcBuilders.standaloneSetup(new LessonController(steps))
                .addFilters(outerFilter)
                .addInterceptors(new TraceInterceptor("outer", steps, false), new TraceInterceptor("gate", steps, true))
                .build();

        var normal = mvc.perform(get(PATH)).andReturn().getResponse();
        check("Filter 包裹 MVC 请求，两层拦截器按相反顺序退出",
                normal.getStatus() == 200 && normal.getContentAsString().equals("done")
                        && steps.equals(List.of("filter-in", "outer-pre", "gate-pre", "controller",
                        "gate-post", "outer-post", "gate-complete", "outer-complete", "filter-out")), steps);

        steps.clear();
        var skipped = mvc.perform(get(PATH).header(SKIP_HEADER, "true")).andReturn().getResponse();
        // gate 自己返回了 false，所以只对更早通过 preHandle 的 outer 执行 afterCompletion。
        check("短路时跳过控制器和 postHandle，先前通过的拦截器仍清理",
                skipped.getStatus() == 204 && steps.equals(List.of("filter-in", "outer-pre", "gate-pre",
                        "outer-complete", "filter-out")), steps);
    }
}
