package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpMediaTypeNotAcceptableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.nio.charset.StandardCharsets;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 用 MockMvc 对照请求体格式、响应格式和 JSON 解码失败。 */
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

        @PostMapping(path = PATH, consumes = MediaType.APPLICATION_JSON_VALUE, produces = "text/plain;charset=UTF-8")
        String describe(@RequestBody Book book) {
            return book.title() + " / " + book.pages() + " 页";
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
        var text = mvc.perform(get(PATH).header(HttpHeaders.ACCEPT, "application/json;q=0.2, text/plain;q=0.9"))
                .andReturn().getResponse();
        check("纯文本的质量权重更高，选择纯文本响应", text.getStatus() == 200
                && MediaType.TEXT_PLAIN.isCompatibleWith(MediaType.parseMediaType(text.getContentType()))
                && StandardCharsets.UTF_8.name().equals(text.getCharacterEncoding())
                && "Java / 42 页".equals(text.getContentAsString()), text.getContentType());

        var specific = mvc.perform(get(PATH).header(HttpHeaders.ACCEPT, "text/*;q=0.8, application/json;q=0.8"))
                .andReturn().getResponse();
        check("权重相同时，精确的 application/json 优先于 text/*",
                specific.getStatus() == 200 && MediaType.APPLICATION_JSON.toString().equals(specific.getContentType()),
                specific.getContentType());

        // 所有可用表示都与 Accept 不匹配时产生 406。415 则通常指请求体的 Content-Type 不受支持。
        var rejected = mvc.perform(get(PATH).accept(MediaType.APPLICATION_XML)).andReturn();
        check("仅接受 XML 时没有匹配的表示，返回 406", rejected.getResponse().getStatus() == 406
                && rejected.getResolvedException() instanceof HttpMediaTypeNotAcceptableException,
                rejected.getResponse().getStatus());

        checkRequestAndResponseTypes(mvc);
    }

    private static void checkRequestAndResponseTypes(MockMvc mvc) throws Exception {
        String book = """
                {"title":"Spring","pages":64}
                """;
        var valid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).accept(MediaType.TEXT_PLAIN)
                .content(book)).andReturn().getResponse();
        check("POST 接收 JSON 并返回 UTF-8 文本", valid.getStatus() == 200
                && StandardCharsets.UTF_8.name().equals(valid.getCharacterEncoding())
                && "Spring / 64 页".equals(valid.getContentAsString()), valid.getContentAsString());

        var wrongInput = mvc.perform(post(PATH).contentType(MediaType.TEXT_PLAIN).accept(MediaType.TEXT_PLAIN)
                .content(book)).andReturn();
        check("请求体内容相同，Content-Type 不受支持时返回 415",
                wrongInput.getResponse().getStatus() == 415
                        && wrongInput.getResolvedException() instanceof HttpMediaTypeNotSupportedException,
                wrongInput.getResolvedException());

        var wrongOutput = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).accept(MediaType.APPLICATION_JSON)
                .content(book)).andReturn();
        check("请求 JSON 可读，Accept 只接受该方法无法生成的 JSON 时返回 406",
                wrongOutput.getResponse().getStatus() == 406
                        && wrongOutput.getResolvedException() instanceof HttpMediaTypeNotAcceptableException,
                wrongOutput.getResolvedException());

        var malformed = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_JSON).accept(MediaType.TEXT_PLAIN)
                .content("{")).andReturn();
        check("请求和响应媒体类型都匹配时，无法解析的 JSON 返回 400",
                malformed.getResponse().getStatus() == 400
                        && malformed.getResolvedException() instanceof HttpMessageNotReadableException,
                malformed.getResolvedException());
    }
}
