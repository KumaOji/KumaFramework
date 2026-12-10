package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.nio.charset.StandardCharsets;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 比较同一 Advice 内的异常匹配与多个 Advice 之间的顺序。 */
public final class SpringExceptionResolutionLesson {
    private static final String PATH = "/lesson/catalog";

    private SpringExceptionResolutionLesson() {}

    public static void main(String[] args) throws Exception {
        var controller = new CatalogController();
        var text = new StringHttpMessageConverter(StandardCharsets.UTF_8);
        var combinedAdvice = new CatalogAdvice();
        var withinAdvice = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(combinedAdvice).setMessageConverters(text).build();
        var rootMatch = withinAdvice.perform(get(PATH)).andReturn().getResponse();
        check("同一 Advice 内优先匹配外层抛出的异常",
                rootMatch.getStatus() == 500 && "无法打开课表".equals(rootMatch.getContentAsString()),
                rootMatch.getStatus() + " / " + rootMatch.getContentAsString());

        // 故意把优先级低的 Advice 放在注册列表前面，匹配顺序仍由 @Order 决定。
        var acrossAdvice = MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(combinedAdvice, new MissingCourseAdvice()).setMessageConverters(text).build();
        var causeMatch = acrossAdvice.perform(get(PATH)).andReturn().getResponse();
        check("高优先级 Advice 可以匹配第二层 cause，并收到具体异常",
                causeMatch.getStatus() == 404 && "缺少课程 java".equals(causeMatch.getContentAsString()),
                causeMatch.getStatus() + " / " + causeMatch.getContentAsString());
    }

    @RestController
    static class CatalogController {
        @GetMapping(PATH)
        String catalog() {
            throw new CatalogUnavailable(new IllegalStateException("读取失败", new CourseMissing("缺少课程 java")));
        }
    }

    @RestControllerAdvice
    @Order(20)
    static class CatalogAdvice {
        @ExceptionHandler
        ResponseEntity<String> onUnavailable(CatalogUnavailable failure) {
            return ResponseEntity.internalServerError().body(failure.getMessage());
        }

        @ExceptionHandler
        ResponseEntity<String> onMissing(CourseMissing failure) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(failure.getMessage());
        }
    }

    @RestControllerAdvice
    @Order(10)
    static class MissingCourseAdvice {
        @ExceptionHandler
        ResponseEntity<String> onMissing(CourseMissing failure) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(failure.getMessage());
        }
    }

    static class CatalogUnavailable extends RuntimeException {
        CatalogUnavailable(Throwable cause) {
            super("无法打开课表", cause);
        }
    }

    static class CourseMissing extends RuntimeException {
        CourseMissing(String message) {
            super(message);
        }
    }
}
