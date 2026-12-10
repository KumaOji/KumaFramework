package com.kuma.cloud.lab.concurrent;

import java.util.concurrent.FutureTask;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 观察子线程构造时的继承、线程池复用以及显式禁用继承。 */
public final class InheritableThreadLocalLesson {
    private InheritableThreadLocalLesson() {}

    public static void main(String[] args) throws Exception {
        var context = new InheritableThreadLocal<String>();
        try {
            context.set("before-construction");
            var childRead = new FutureTask<>(context::get);
            Thread child = Thread.ofPlatform().unstarted(childRead);
            context.set("before-start");
            child.start();
            String initial = get(childRead);
            check("新线程继承构造时的值，父线程在 start 前的改动不会传入",
                    "before-construction".equals(initial) && "before-start".equals(context.get()), initial);

            workers(1, pool -> {
                context.set("first-submission");
                String first = get(pool.submit(context::get));
                context.set("second-submission");
                String second = get(pool.submit(context::get));
                check("复用同一工作线程时，第二次提交不会重新继承",
                        "first-submission".equals(first) && first.equals(second), first + " / " + second);
            });

            var optedOut = new FutureTask<>(context::get);
            Thread.ofPlatform().inheritInheritableThreadLocals(false).start(optedOut);
            String cleared = get(optedOut);
            check("创建线程时可禁用继承", cleared == null, cleared);
        } finally {
            context.remove();
        }
    }
}
