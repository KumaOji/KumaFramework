package com.kuma.cloud.lab.spring.http;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.mock.http.client.MockClientHttpResponse;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStreamReader;
import java.io.SequenceInputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;

/** 在 RestClient 的响应处理范围内逐行读取 UTF-8 JSON。 */
public final class SpringRestClientLineStreamLesson {
    private static final String BASE = "https://catalog.example.test";
    private static final MediaType NDJSON = MediaType.parseMediaType("application/x-ndjson");
    private static final JsonMapper MAPPER = JsonMapper.builder()
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .build();

    private SpringRestClientLineStreamLesson() {}

    public record Course(String title) {}

    private static final class InvalidLine extends RuntimeException {
        InvalidLine(int number, JacksonException cause) {
            super("第 " + number + " 行不是有效的课程 JSON", cause);
        }
    }

    public static void main(String[] args) {
        var builder = RestClient.builder().baseUrl(BASE);
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = builder.build();

        var good = response("{\"title\":\"入", "门\"}\r", "\n{\"title\":\"Spring\"}\n");
        var corrupt = response("{\"title\":\"Java\"}\n", "\n{\"title\":");
        server.expect(requestTo(BASE + "/courses")).andRespond(request -> good);
        server.expect(requestTo(BASE + "/corrupt")).andRespond(request -> corrupt);

        List<Course> imported = new ArrayList<>();
        int count = read(client, "/courses", imported::add);
        check("分段提供的响应可逐行还原成两个课程对象",
                count == 2 && imported.equals(List.of(new Course("入门"), new Course("Spring"))), imported);

        List<Course> prefix = new ArrayList<>();
        try {
            read(client, "/corrupt", prefix::add);
            throw new IllegalStateException("截断的 JSON 应报告行号");
        } catch (InvalidLine failure) {
            check("第三行出错前已经交付第一行，空行也占用一个物理行号",
                    failure.getMessage().startsWith("第 3 行") && prefix.equals(List.of(new Course("Java"))),
                    List.of(failure.getMessage(), prefix));
        }
        server.verify();
    }

    private static int read(RestClient client, String path, Consumer<Course> consumer) {
        return client.get().uri(path).accept(NDJSON).exchange((request, response) -> {
            if (!response.getStatusCode().is2xxSuccessful()) {
                throw new IllegalStateException("课程响应失败：" + response.getStatusCode());
            }
            int lineNumber = 0;
            int count = 0;
            try (var reader = new BufferedReader(new InputStreamReader(response.getBody(), UTF_8))) {
                for (String line; (line = reader.readLine()) != null; ) {
                    lineNumber++;
                    if (line.isBlank()) {
                        continue;
                    }
                    Course course;
                    try {
                        course = MAPPER.readValue(line, Course.class);
                    } catch (JacksonException failure) {
                        throw new InvalidLine(lineNumber, failure);
                    }
                    consumer.accept(course);
                    count++;
                }
            }
            return count;
        });
    }

    private static MockClientHttpResponse response(String... parts) {
        var streams = Arrays.stream(parts).map(part -> new ByteArrayInputStream(part.getBytes(UTF_8))).toList();
        var body = new SequenceInputStream(Collections.enumeration(streams));
        var response = new MockClientHttpResponse(body, HttpStatus.OK);
        response.getHeaders().setContentType(NDJSON);
        return response;
    }
}
