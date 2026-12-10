package com.kuma.cloud.lab.javacore.jvm;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 StackWalker 按需读取当前线程的调用栈。 */
public final class StackWalkerLesson {
    private static final StackWalker WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    private StackWalkerLesson() {}

    private record CallTrace(Class<?> caller, List<String> methods) {}

    private static final class Catalog {
        CallTrace show() {
            return capture();
        }
    }

    private static CallTrace capture() {
        // getCallerClass 获取调用 capture 的类。RETAIN_CLASS_REFERENCE 允许取得 Class 对象。
        Class<?> caller = WALKER.getCallerClass();
        List<String> methods = WALKER.walk(frames -> frames.limit(3).map(StackWalker.StackFrame::getMethodName).toList());
        return new CallTrace(caller, methods);
    }

    public static void main(String[] args) {
        CallTrace trace = new Catalog().show();
        check("从捕获现场向外读到 capture、show 和 main",
                trace.caller() == Catalog.class && trace.methods().equals(List.of("capture", "show", "main")), trace);

        // 需要返回调用信息时，在 walk 的回调内收集结果。原始帧流不能带出去继续消费。
        var escaped = WALKER.walk(frames -> frames);
        boolean closed = false;
        try {
            escaped.count();
        } catch (IllegalStateException expected) {
            closed = true;
        }
        check("walk 返回后，外部消费帧流会失败", closed, closed);
    }
}
