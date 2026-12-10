package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.DeferredResult;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;

/** 用 MockMvc 观察 DeferredResult 初始请求、后台完成和异步分派。 */
public final class SpringDeferredResultLesson {
    private static final String PATH = "/lesson/deferred-catalog";

    private SpringDeferredResultLesson() {}

    public static void main(String[] args) throws Exception {
        var controller = new CatalogController();
        var mvc = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new CatalogAdvice()).build();

        workers(1, pool -> {
            var initial = mvc.perform(MockMvcRequestBuilders.get(PATH)).andReturn();
            var pending = controller.nextPending();
            check("控制器返回时已启动异步处理，结果和正文仍在等待",
                    initial.getRequest().isAsyncStarted() && !pending.hasResult()
                            && initial.getResponse().getContentAsByteArray().length == 0,
                    initial.getRequest().isAsyncStarted());

            var supplied = get(pool.submit(() -> pending.setResult("catalog ready")));
            boolean repeated = pending.setResult("late result");
            var success = mvc.perform(asyncDispatch(initial)).andReturn().getResponse();
            check("后台首次完成后，异步分派产生 200 和原始结果",
                    supplied && !repeated && success.getStatus() == 200 && "catalog ready".equals(success.getContentAsString()),
                    success.getStatus() + " / " + success.getContentAsString());

            var failing = mvc.perform(MockMvcRequestBuilders.get(PATH)).andReturn();
            var pendingFailure = controller.nextPending();
            var failed = get(pool.submit(() -> pendingFailure.setErrorResult(new CatalogBusy())));
            var error = mvc.perform(asyncDispatch(failing)).andReturn().getResponse();
            check("后台提交的异常进入 MVC 的异常处理器",
                    failed && error.getStatus() == 503 && "catalog busy".equals(error.getContentAsString()),
                    error.getStatus() + " / " + error.getContentAsString());
        });
    }

    @RestController
    static class CatalogController {
        private final LinkedBlockingQueue<DeferredResult<String>> pending = new LinkedBlockingQueue<>();

        @GetMapping(PATH)
        DeferredResult<String> catalog() {
            var result = new DeferredResult<String>(5_000L);
            pending.add(result);
            return result;
        }

        DeferredResult<String> nextPending() throws InterruptedException {
            var result = pending.poll(5, TimeUnit.SECONDS);
            if (result == null) {
                throw new IllegalStateException("没有待完成的课表请求");
            }
            return result;
        }
    }

    @RestControllerAdvice
    static class CatalogAdvice {
        @ExceptionHandler(CatalogBusy.class)
        ResponseEntity<String> busy() {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body("catalog busy");
        }
    }

    static final class CatalogBusy extends RuntimeException {}
}
