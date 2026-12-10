package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;

/** 验证 multipart 中每个具名部件的内容类型和绑定行为。 */
public final class SpringMultipartRequestLesson {
    private static final String PATH = "/lesson/submissions";

    private SpringMultipartRequestLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new SubmissionController()).build();
        byte[] description = "{\"title\":\"分块解码\"}".getBytes(StandardCharsets.UTF_8);
        byte[] content = "UTF-8 实验\n第二行".getBytes(StandardCharsets.UTF_8);
        var metadata = new MockMultipartFile("metadata", "metadata.json", MediaType.APPLICATION_JSON_VALUE, description);
        var document = new MockMultipartFile("document", "outline.txt", MediaType.TEXT_PLAIN_VALUE, content);

        var response = mvc.perform(multipart(PATH).file(metadata).file(document)).andReturn().getResponse();
        var receipt = JsonMapper.builder().build().readValue(response.getContentAsByteArray(), Receipt.class);
        check("同一请求中 JSON 转成元数据对象，文件作为独立部件读取",
                response.getStatus() == 201 && new Receipt("分块解码", content.length, "UTF-8 实验").equals(receipt),
                receipt);

        var missing = mvc.perform(multipart(PATH).file(metadata)).andReturn();
        check("缺少必需的 document 部件时返回 400",
                missing.getResponse().getStatus() == 400
                        && missing.getResolvedException() instanceof MissingServletRequestPartException failure
                        && "document".equals(failure.getRequestPartName()), missing.getResponse().getStatus());

        var wrongType = new MockMultipartFile("metadata", "metadata.txt", MediaType.TEXT_PLAIN_VALUE, description);
        var unsupported = mvc.perform(multipart(PATH).file(wrongType).file(document)).andReturn();
        check("JSON 字节标成 text/plain 时，元数据部件返回 415",
                unsupported.getResponse().getStatus() == 415
                        && unsupported.getResolvedException() instanceof HttpMediaTypeNotSupportedException,
                unsupported.getResponse().getStatus());
    }

    @RestController
    static class SubmissionController {
        @PostMapping(path = PATH, consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
        ResponseEntity<Receipt> submit(@RequestPart("metadata") Metadata metadata,
                                       @RequestPart("document") MultipartFile document) throws IOException {
            try (var reader = new BufferedReader(new InputStreamReader(document.getInputStream(), StandardCharsets.UTF_8))) {
                return ResponseEntity.status(HttpStatus.CREATED)
                        .body(new Receipt(metadata.title(), document.getSize(), reader.readLine()));
            }
        }
    }

    record Metadata(String title) {}

    record Receipt(String title, long bytes, String firstLine) {}
}
