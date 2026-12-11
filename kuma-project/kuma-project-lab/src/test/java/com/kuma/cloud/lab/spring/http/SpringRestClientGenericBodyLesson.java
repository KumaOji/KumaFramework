package com.kuma.cloud.lab.spring.http;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import tools.jackson.databind.exc.InvalidFormatException;

import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** 对照原始响应类型和保留嵌套泛型的 RestClient 消息转换。 */
public final class SpringRestClientGenericBodyLesson {
    private static final String BASE = "https://catalog.example.test";

    private SpringRestClientGenericBodyLesson() {}

    public record Course(String title, int edition) {}

    public record Envelope<T>(T data) {}

    public static void main(String[] args) {
        var builder = RestClient.builder().baseUrl(BASE);
        var server = MockRestServiceServer.bindTo(builder).build();
        var client = builder.build();
        String body = """
                {"data":[{"title":"Java","edition":25},{"title":"Spring","edition":7}]}
                """;
        server.expect(requestTo(BASE + "/raw")).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/typed")).andRespond(withSuccess(body, MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/invalid")).andRespond(withSuccess("""
                {"data":[{"title":"Java","edition":"current"}]}
                """, MediaType.APPLICATION_JSON));

        Envelope<?> raw = client.get().uri("/raw").retrieve().body(Envelope.class);
        check("只提供外层类时，列表中的课程对象读成 Map",
                raw != null && raw.data() instanceof List<?> items && items.size() == 2
                        && items.getFirst() instanceof Map<?, ?> fields && "Java".equals(fields.get("title")),
                raw);

        var type = new ParameterizedTypeReference<Envelope<List<Course>>>() {};
        var typed = client.get().uri("/typed").retrieve().body(type);
        var expected = new Envelope<>(List.of(new Course("Java", 25), new Course("Spring", 7)));
        check("提供完整泛型签名后，嵌套列表映射为 Course 对象", expected.equals(typed), typed);

        try {
            client.get().uri("/invalid").retrieve().body(type);
            throw new IllegalStateException("非法版号应导致转换失败");
        } catch (RestClientException failure) {
            Throwable cause = failure.getMostSpecificCause();
            check("带类型的消息转换报告非法版号", cause instanceof InvalidFormatException,
                    cause.getClass().getSimpleName());
        }
        server.verify();
    }
}
