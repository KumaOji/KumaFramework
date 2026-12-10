package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 用 MockMvc 比较同一路径的 JSON 和纯文本表示形式。 */
public final class SpringMvcNegotiationLesson {
    private static final String PATH = "/lesson/book";

    private SpringMvcNegotiationLesson() {}

    record Book(String title, int pages) {}

    @RestController
    static class BookController {
        @GetMapping(value = PATH, produces = MediaType.APPLICATION_JSON_VALUE)
        Book json() {
            return new Book("Java", 42);
        }

        // UTF-8 是该文本表示的一部分。只声明 text/plain 时，默认字符串转换器可能采用其他字符集。
        @GetMapping(value = PATH, produces = "text/plain;charset=UTF-8")
        String text() {
            return "Java / 42 页";
        }
    }

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new BookController()).build();
        // 请求方通过 Accept 表示可接受的响应格式。媒体类型匹配后，再由相应转换器输出结果。
        var json = mvc.perform(get(PATH).accept(MediaType.APPLICATION_JSON)).andReturn().getResponse();
        var book = JsonMapper.builder().build().readValue(json.getContentAsByteArray(), Book.class);
        check("请求 JSON 时使用对象响应", json.getStatus() == 200
                && MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(json.getContentType()))
                && book.equals(new Book("Java", 42)), book);

        // 当多种格式均可接受时，q 值表达相对偏好。即使 JSON 写在前面，较高 q 的文本仍应胜出。
        var text = mvc.perform(get(PATH).header("Accept", "application/json;q=0.2, text/plain;q=0.9"))
                .andReturn().getResponse();
        check("纯文本的质量权重更高，选择纯文本响应", text.getStatus() == 200
                && MediaType.TEXT_PLAIN.isCompatibleWith(MediaType.parseMediaType(text.getContentType()))
                && StandardCharsets.UTF_8.name().equals(text.getCharacterEncoding())
                && "Java / 42 页".equals(text.getContentAsString()), text.getContentType());

        // 所有可用表示都与 Accept 不匹配时产生 406。415 则通常指请求体的 Content-Type 不受支持。
        var rejected = mvc.perform(get(PATH).accept(MediaType.APPLICATION_XML)).andReturn();
        check("仅接受 XML 时没有匹配的表示，返回 406", rejected.getResponse().getStatus() == 406
                && rejected.getResolvedException() instanceof HttpMediaTypeNotAcceptableException,
                rejected.getResponse().getStatus());
    }
}
