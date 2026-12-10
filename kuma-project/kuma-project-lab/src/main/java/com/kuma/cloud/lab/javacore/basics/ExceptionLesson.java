package com.kuma.cloud.lab.javacore.basics;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 练习抛出、捕获和传递异常，以及 finally 的执行顺序。 */
public final class ExceptionLesson {
    private ExceptionLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 异常：throw、throws、catch、finally 和 cause ---");
        List<String> steps = new ArrayList<>();
        try {
            steps.add("try");
            loadAnswer(false);
            throw new IllegalStateException("预期读取失败");
        } catch (IOException failure) {
            // 受检异常需要捕获或继续声明，这里在调用方捕获。
            steps.add("catch");
            check("捕获 IOException 并读取异常信息", failure.getMessage().equals("答案不可用"), failure.getMessage());
        } finally {
            // 无论从 try 正常继续还是进入 catch，离开时都会执行此处。
            steps.add("finally");
        }
        check("异常分支执行 try → catch → finally", steps.equals(List.of("try", "catch", "finally")), steps);

        try {
            readForDisplay(false);
            throw new IllegalStateException("预期包装后的异常");
        } catch (UncheckedIOException failure) {
            // getCause() 找到被包装的 IOException，调用方仍可追查最初的失败。
            check("包装异常时保留原因", failure.getCause().getMessage().equals("答案不可用"), failure.getCause());
        }
        check("读取成功时直接返回值", readForDisplay(true) == 42, 42);

        // JVM 的 -ea 开关决定是否执行 assert。现有的 check 会继续校验两种模式的结果。
        boolean assertionCaught = false;
        try {
            assert false : "断言已启用";
        } catch (AssertionError expected) {
            assertionCaught = true;
        }
        boolean enabled = ExceptionLesson.class.desiredAssertionStatus();
        check("assert 按 JVM 开关执行", assertionCaught == enabled, enabled ? "on" : "off");
    }

    // throws 声明可能交给调用方的异常类型。throw 在运行时抛出一个异常对象。
    private static int loadAnswer(boolean available) throws IOException {
        if (!available) {
            throw new IOException("答案不可用");
        }
        return 42;
    }

    private static int readForDisplay(boolean available) {
        try {
            return loadAnswer(available);
        } catch (IOException cause) {
            // 转成非受检异常，并传入原始异常作为 cause。
            throw new UncheckedIOException("显示答案失败", cause);
        }
    }
}
