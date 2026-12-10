package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.time.Duration;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 验证 ETag 与 If-None-Match 如何影响 GET 的响应状态和正文。 */
public final class SpringConditionalGetLesson {
    private static final String PATH = "/lesson/syllabus";

    private SpringConditionalGetLesson() {}

    record Syllabus(String title, int revision) {}

    @RestController
    static class SyllabusController {
        private Syllabus syllabus = new Syllabus("Java 基础", 1);

        @GetMapping(PATH)
        ResponseEntity<Syllabus> getSyllabus() {
            // ETag 取自当前响应版本。版本变化时，先前保存的验证器不再匹配。
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePrivate())
                    .eTag("syllabus-" + syllabus.revision())
                    .body(syllabus);
        }

        void publishRevision(Syllabus next) {
            syllabus = next;
        }
    }

    public static void main(String[] args) throws Exception {
        var controller = new SyllabusController();
        var mvc = MockMvcBuilders.standaloneSetup(controller).build();
        var mapper = JsonMapper.builder().build();
        var initial = mvc.perform(get(PATH)).andReturn().getResponse();
        String previousTag = initial.getHeader(HttpHeaders.ETAG);
        String cacheControl = initial.getHeader(HttpHeaders.CACHE_CONTROL);
        Syllabus original = mapper.readValue(initial.getContentAsByteArray(), Syllabus.class);
        check("首次请求取得版本、缓存提示和完整正文",
                initial.getStatus() == 200 && "\"syllabus-1\"".equals(previousTag)
                        && cacheControl != null && cacheControl.contains("max-age=300") && cacheControl.contains("private")
                        && original.equals(new Syllabus("Java 基础", 1)), original);

        // 客户端回传上次的 ETag，当前表示一致时由 Spring 返回 304，客户端可以复用已保存的正文。
        var unchanged = mvc.perform(get(PATH).header(HttpHeaders.IF_NONE_MATCH, previousTag)).andReturn().getResponse();
        check("版本匹配返回 304 且没有响应正文",
                unchanged.getStatus() == 304 && unchanged.getContentAsByteArray().length == 0, unchanged.getStatus());

        controller.publishRevision(new Syllabus("Java 与 Spring", 2));
        var updated = mvc.perform(get(PATH).header(HttpHeaders.IF_NONE_MATCH, previousTag)).andReturn().getResponse();
        Syllabus changed = mapper.readValue(updated.getContentAsByteArray(), Syllabus.class);
        check("客户端带旧 ETag 请求新版本时，返回 200 和新内容",
                updated.getStatus() == 200 && "\"syllabus-2\"".equals(updated.getHeader(HttpHeaders.ETAG))
                        && changed.equals(new Syllabus("Java 与 Spring", 2)), changed);
    }
}
