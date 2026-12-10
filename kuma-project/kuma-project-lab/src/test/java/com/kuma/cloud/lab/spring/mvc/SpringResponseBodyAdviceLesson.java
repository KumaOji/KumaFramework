package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageConverter;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.server.ServerHttpRequest;
import org.springframework.http.server.ServerHttpResponse;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseBodyAdvice;
import tools.jackson.databind.json.JsonMapper;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 在 Jackson 写出前包装明确选择的 JSON 响应。 */
public final class SpringResponseBodyAdviceLesson {
    private static final String ROOT = "/lesson/representations";

    private SpringResponseBodyAdviceLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new CatalogController())
                .setControllerAdvice(new EnvelopeAdvice()).build();
        var mapper = JsonMapper.builder().build();

        var wrapped = mvc.perform(get(ROOT + "/wrapped")).andReturn().getResponse();
        var wrappedJson = mapper.readTree(wrapped.getContentAsByteArray());
        check("标注的 JSON 响应在写出前加入 data 层",
                wrapped.getStatus() == 200 && wrappedJson.path("data").path("title").asString().equals("Java")
                        && !wrappedJson.has("title"), wrappedJson);

        var unchanged = mvc.perform(get(ROOT + "/plain")).andReturn().getResponse();
        var plainJson = mapper.readTree(unchanged.getContentAsByteArray());
        check("未标注的 JSON 响应保留原结构",
                unchanged.getStatus() == 200 && plainJson.path("title").asString().equals("Spring")
                        && !plainJson.has("data"), plainJson);

        var text = mvc.perform(get(ROOT + "/text")).andReturn().getResponse();
        check("纯文本使用自己的转换器，保留原正文",
                text.getStatus() == 200 && "catalog ready".equals(text.getContentAsString()), text.getContentAsString());
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @interface WrapResponse {}

    @RestControllerAdvice
    static class EnvelopeAdvice implements ResponseBodyAdvice<Object> {
        @Override
        public boolean supports(MethodParameter returnType, Class<? extends HttpMessageConverter<?>> converterType) {
            // 支持判断同时依赖方法标记和 MVC 已选择的消息转换器。
            return returnType.hasMethodAnnotation(WrapResponse.class)
                    && JacksonJsonHttpMessageConverter.class.isAssignableFrom(converterType);
        }

        @Override
        public Object beforeBodyWrite(Object body, MethodParameter returnType, MediaType contentType,
                                      Class<? extends HttpMessageConverter<?>> converterType,
                                      ServerHttpRequest request, ServerHttpResponse response) {
            return new Envelope(body);
        }
    }

    @RestController
    static class CatalogController {
        @WrapResponse
        @GetMapping(path = ROOT + "/wrapped", produces = MediaType.APPLICATION_JSON_VALUE)
        Course wrapped() {
            return new Course("Java");
        }

        @GetMapping(path = ROOT + "/plain", produces = MediaType.APPLICATION_JSON_VALUE)
        Course plain() {
            return new Course("Spring");
        }

        @WrapResponse
        @GetMapping(path = ROOT + "/text", produces = MediaType.TEXT_PLAIN_VALUE)
        String text() {
            return "catalog ready";
        }
    }

    record Course(String title) {}

    record Envelope(Object data) {}
}
