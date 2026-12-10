package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 用 MockMvc 验证 Resource 响应的完整内容、部分内容与不可满足的范围。 */
public final class SpringHttpRangeLesson {
    private static final String PATH = "/lesson/archive-bytes";
    private static final String CONTENT = "0123456789";

    private SpringHttpRangeLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new DownloadController()).build();
        var whole = mvc.perform(get(PATH)).andReturn().getResponse();
        check("未提供 Range 时返回完整资源并声明支持字节范围",
                whole.getStatus() == 200 && CONTENT.equals(whole.getContentAsString())
                        && "bytes".equals(whole.getHeader(HttpHeaders.ACCEPT_RANGES)), whole.getContentAsString());

        verifyRange(mvc, "bytes=2-5", "2345", "bytes 2-5/10");
        verifyRange(mvc, "bytes=-2", "89", "bytes 8-9/10");

        var invalid = mvc.perform(get(PATH).header(HttpHeaders.RANGE, "bytes=10-"))
                .andReturn().getResponse();
        check("起点超过最后一个字节时返回 416 和资源总长度",
                invalid.getStatus() == 416 && "bytes */10".equals(invalid.getHeader(HttpHeaders.CONTENT_RANGE)),
                invalid.getHeader(HttpHeaders.CONTENT_RANGE));
    }

    private static void verifyRange(MockMvc mvc, String requested, String body, String expectedRange) throws Exception {
        var partial = mvc.perform(get(PATH).header(HttpHeaders.RANGE, requested)).andReturn().getResponse();
        check("有效范围返回 206、实际范围和对应字节",
                partial.getStatus() == 206 && body.equals(partial.getContentAsString())
                        && expectedRange.equals(partial.getHeader(HttpHeaders.CONTENT_RANGE)),
                partial.getHeader(HttpHeaders.CONTENT_RANGE) + " / " + partial.getContentAsString());
    }

    @RestController
    static class DownloadController {
        @GetMapping(PATH)
        ResponseEntity<Resource> download() {
            return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(new ByteArrayResource(CONTENT.getBytes(StandardCharsets.US_ASCII)));
        }
    }
}
