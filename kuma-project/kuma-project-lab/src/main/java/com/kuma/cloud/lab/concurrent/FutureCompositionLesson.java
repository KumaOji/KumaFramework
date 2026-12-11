package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.atomic.AtomicReference;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用可控的完成时机比较 thenCompose、allOf 与异常恢复。 */
public final class FutureCompositionLesson {
    private FutureCompositionLesson() {}

    public static void main(String[] args) {
        var bookId = new CompletableFuture<String>();
        var pages = new CompletableFuture<Integer>();
        // 下一步本身会返回 Future。thenApply 保留两层，thenCompose 将它们接成单层。
        var nested = bookId.thenApply(id -> pages);
        var flat = bookId.thenCompose(id -> pages);
        bookId.complete("java");
        check("外层已拿到内层 Future，扁平化后的结果仍等待页数",
                nested.getNow(null) == pages && !flat.isDone(), flat.isDone());

        var title = new CompletableFuture<String>();
        // allOf 只是等待多个结果的完成信号。需要值时再读取各原始 Future。
        var ready = CompletableFuture.allOf(flat, title);
        pages.complete(42);
        check("一个结果完成时 allOf 仍在等待另一个", flat.join() == 42 && !ready.isDone(), ready.isDone());
        title.complete("Java");
        ready.join();
        String summary = title.join() + " / " + flat.join() + " 页";
        check("两个结果都完成后拼接标题和页数", "Java / 42 页".equals(summary), summary);

        var original = CompletableFuture.<String>failedFuture(new IllegalArgumentException("缺少课程标题"));
        String fallback = original.exceptionally(error -> "未命名").join();
        // exceptionally 生成一个恢复后的新结果，原阶段的失败状态保持不变。
        try {
            original.join();
            throw new IllegalStateException("读取原阶段时应该仍然失败");
        } catch (CompletionException expected) {
            check("恢复分支提供回退值，原阶段仍保留失败原因",
                    fallback.equals("未命名") && expected.getCause() instanceof IllegalArgumentException,
                    fallback + " / " + expected.getCause());
        }

        var failure = new IllegalStateException("课时服务暂不可用");
        var observedError = new AtomicReference<Throwable>();
        var failed = CompletableFuture.<Integer>failedFuture(failure);
        var observed = failed.whenComplete((value, error) -> observedError.set(error));
        int recoveredHours = failed.handle((value, error) -> error == null ? value : 0).join();
        check("whenComplete 可以观察原异常，但返回阶段仍然失败",
                observedError.get() == failure && observed.exceptionNow() == failure, observedError.get());
        check("handle 可以把异常完成转成正常值",
                recoveredHours == 0 && failed.exceptionNow() == failure, recoveredHours);

        checkDeferredRecovery();
    }

    private static void checkDeferredRecovery() {
        var primary = new CompletableFuture<String>();
        var backup = new CompletableFuture<String>();
        var observed = new AtomicReference<Throwable>();
        var recovered = primary.exceptionallyCompose(error -> {
            observed.set(error);
            return backup;
        });
        var failure = new IllegalStateException("主目录暂不可用");
        primary.completeExceptionally(failure);
        check("失败后回退到另一个阶段，最终结果等待备用目录完成",
                observed.get() == failure && !recovered.isDone(), recovered.state());
        backup.complete("本地目录");
        check("备用阶段完成后返回结果，原阶段仍保留原异常",
                "本地目录".equals(recovered.join()) && primary.exceptionNow() == failure,
                List.of(recovered.resultNow(), primary.state()));

        var failing = CompletableFuture.<String>failedFuture(failure);
        var pending = new CompletableFuture<String>();
        var all = CompletableFuture.allOf(failing, pending);
        check("allOf 在一项失败后仍等待未完成的阶段", !all.isDone(), all.state());
        pending.complete("另一项完成");
        try {
            all.join();
            throw new IllegalStateException("聚合阶段应报告原异常");
        } catch (CompletionException expected) {
            check("最后一项完成后，allOf 报告失败阶段的原因",
                    expected.getCause() == failure && "另一项完成".equals(pending.resultNow()), expected.getCause());
        }
    }
}
