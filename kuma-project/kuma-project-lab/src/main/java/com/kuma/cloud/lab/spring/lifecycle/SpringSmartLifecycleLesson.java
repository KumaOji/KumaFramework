package com.kuma.cloud.lab.spring.lifecycle;

import org.springframework.context.SmartLifecycle;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 SmartLifecycle 自动启动、手动启动和停止顺序。 */
public final class SpringSmartLifecycleLesson {
    private SpringSmartLifecycleLesson() {}

    private static final class Component implements SmartLifecycle {
        private final String name;
        private final int phase;
        private final boolean automatic;
        private final List<String> steps;
        private boolean running;

        Component(String name, int phase, boolean automatic, List<String> steps) {
            this.name = name;
            this.phase = phase;
            this.automatic = automatic;
            this.steps = steps;
        }

        @Override
        public boolean isAutoStartup() {
            return automatic;
        }

        @Override
        public int getPhase() {
            return phase;
        }

        @Override
        public boolean isRunning() {
            return running;
        }

        @Override
        public void start() {
            running = true;
            steps.add("start:" + name);
        }

        @Override
        public void stop() {
            running = false;
            steps.add("stop:" + name);
        }

        @Override
        public void stop(Runnable callback) {
            stop();
            // 组件完成停止后通知容器，后续阶段才可继续关闭。
            callback.run();
        }
    }

    public static void main(String[] args) {
        List<String> steps = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("listener", Component.class, () -> new Component("listener", 20, true, steps));
            context.registerBean("storage", Component.class, () -> new Component("storage", -10, true, steps));
            context.registerBean("manual", Component.class, () -> new Component("manual", 0, false, steps));
            context.refresh();
            // 故意先注册监听器。生命周期启动按 phase 从小到大，autoStartup=false 的组件先保留未启动。
            check("刷新时先启动低阶段的 storage，再启动 listener",
                    steps.equals(List.of("start:storage", "start:listener")), steps);

            context.start();
            check("手动启动时只追加先前没自动启动的组件",
                    steps.equals(List.of("start:storage", "start:listener", "start:manual")), steps);
        }
        check("关闭时 phase 从大到小，先停止监听器再停止存储",
                steps.equals(List.of("start:storage", "start:listener", "start:manual",
                        "stop:listener", "stop:manual", "stop:storage")), steps);

        List<String> explicit = new ArrayList<>();
        try (var context = new AnnotationConfigApplicationContext()) {
            context.registerBean("storage", Component.class, () -> new Component("storage", 20, true, explicit));
            context.registerBean("listener", Component.class, () -> new Component("listener", -10, true, explicit),
                    definition -> definition.setDependsOn("storage"));
            context.refresh();
        }
        // 显式依赖优先于 phase，避免依赖组件晚启动、早关闭。
        check("depends-on 保证存储先启动且后停止",
                explicit.equals(List.of("start:storage", "start:listener", "stop:listener", "stop:storage")), explicit);
    }
}
