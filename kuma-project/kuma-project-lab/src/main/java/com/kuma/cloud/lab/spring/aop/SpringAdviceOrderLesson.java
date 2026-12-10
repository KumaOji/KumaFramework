package com.kuma.cloud.lab.spring.aop;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.core.annotation.Order;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用两个 @Around 切面观察进入、退出以及目标抛错时的顺序。 */
public final class SpringAdviceOrderLesson {
    private SpringAdviceOrderLesson() {}

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    public @interface Traced {}

    @EnableAspectJAutoProxy
    static class LessonConfig {}

    static final class Timeline {
        final List<String> steps = new ArrayList<>();
    }

    public static class Renderer {
        private final Timeline timeline;

        Renderer(Timeline timeline) {
            this.timeline = timeline;
        }

        @Traced
        public String render(String name) {
            timeline.steps.add("target");
            if (name.isBlank()) {
                throw new IllegalArgumentException("缺少课程名称");
            }
            return "[" + name + "]";
        }
    }

    @Aspect
    @Order(10)
    static class OuterAspect {
        private final Timeline timeline;

        OuterAspect(Timeline timeline) {
            this.timeline = timeline;
        }

        @Around(value = "@annotation(traced)", argNames = "joinPoint,traced")
        public Object around(ProceedingJoinPoint joinPoint, Traced traced) throws Throwable {
            return trace(joinPoint, timeline, "outer");
        }
    }

    @Aspect
    @Order(20)
    static class InnerAspect {
        private final Timeline timeline;

        InnerAspect(Timeline timeline) {
            this.timeline = timeline;
        }

        @Around(value = "@annotation(traced)", argNames = "joinPoint,traced")
        public Object around(ProceedingJoinPoint joinPoint, Traced traced) throws Throwable {
            return trace(joinPoint, timeline, "inner");
        }
    }

    private static Object trace(ProceedingJoinPoint joinPoint, Timeline timeline, String label) throws Throwable {
        timeline.steps.add(label + "-in");
        try {
            // proceed 执行链路中的下一项。若省略它，后续切面和目标方法都不会执行。
            return joinPoint.proceed();
        } finally {
            // 正常返回和抛异常都会执行这里，退出顺序与进入相反。
            timeline.steps.add(label + "-out");
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(
                LessonConfig.class, InnerAspect.class, OuterAspect.class, Renderer.class, Timeline.class)) {
            Renderer renderer = context.getBean(Renderer.class);
            List<String> steps = context.getBean(Timeline.class).steps;
            List<String> expected = List.of("outer-in", "inner-in", "target", "inner-out", "outer-out");

            // @Order 数字小的切面优先进入并最后退出。故意先注册内层切面，以观察注解决定的顺序。
            String result = renderer.render("Java");
            check("正常返回时内外切面包裹目标方法", result.equals("[Java]") && steps.equals(expected), steps);

            steps.clear();
            try {
                renderer.render("");
                throw new IllegalStateException("目标方法应该拒绝空白名称");
            } catch (IllegalArgumentException failure) {
                check("异常路径保持原始异常并执行两层清理",
                        "缺少课程名称".equals(failure.getMessage()) && steps.equals(expected), steps);
            }
        }
    }
}
