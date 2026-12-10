package com.kuma.cloud.lab.spring.http;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** 用 MockRestServiceServer 验证 URI 展开、JSON 解码、错误响应与声明式 HTTP 接口。 */
public final class SpringRestClientLesson {
    private static final String BASE = "https://catalog.invalid";

    private SpringRestClientLesson() {}

    public record Book(String id, String title) {}

    public interface Catalog {
        @GetExchange(url = "/books/{id}", accept = MediaType.APPLICATION_JSON_VALUE)
        Book getBook(@PathVariable("id") String id);
    }

    private static final class BookMissing extends RuntimeException {
        BookMissing(String id) {
            super(id);
        }
    }

    public static void main(String[] args) {
        var builder = RestClient.builder().baseUrl(BASE);
        // MockRestServiceServer 接管请求执行，不监听端口。预期请求仍会校验实际 URI 和 HTTP 方法。
        var server = MockRestServiceServer.bindTo(builder).build();
        RestClient client = builder.build();
        server.expect(requestTo(BASE + "/search?term=Java%20%26%20Spring")).andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("{\"id\":\"guide\",\"title\":\"Java & Spring\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(BASE + "/books/missing")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo(BASE + "/books/custom-missing")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo(BASE + "/books/java")).andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE))
                .andRespond(withSuccess("{\"id\":\"java\",\"title\":\"Java Reader\"}", MediaType.APPLICATION_JSON));

        // 使用 URI 模板，查询变量中的空格和 & 会编码，避免 & 被误解为另一个查询参数。
        Book found = client.get().uri("/search?term={term}", "Java & Spring").accept(MediaType.APPLICATION_JSON)
                .retrieve().body(Book.class);
        check("JSON 正常转成 Book，搜索词按一个参数发送",
                new Book("guide", "Java & Spring").equals(found), found);

        // retrieve 终结处理默认把 404 作为失败。调用方不能把 body() 视为缺失时自动返回 null。
        try {
            client.get().uri("/books/{id}", "missing").retrieve().body(Book.class);
            throw new IllegalStateException("404 应该报告客户端异常");
        } catch (HttpClientErrorException.NotFound expected) {
            check("默认 404 产生 HttpClientErrorException.NotFound",
                    expected.getStatusCode() == HttpStatus.NOT_FOUND, expected.getStatusCode());
        }

        try {
            client.get().uri("/books/{id}", "custom-missing").retrieve()
                    .onStatus(status -> status.value() == 404, (request, response) -> {
                        throw new BookMissing("custom-missing");
                    })
                    .body(Book.class);
            throw new IllegalStateException("指定的 404 处理器应该产生领域异常");
        } catch (BookMissing expected) {
            check("onStatus 可以将 404 转成自己的书目缺失异常",
                    "custom-missing".equals(expected.getMessage()), expected.getMessage());
        }

        // 同一个 RestClient 可以作为 @GetExchange 接口代理的底层实现。
        Catalog catalog = HttpServiceProxyFactory.builderFor(RestClientAdapter.create(client)).build().createClient(Catalog.class);
        Book declared = catalog.getBook("java");
        check("声明式接口完成路径替换和 JSON 转换", new Book("java", "Java Reader").equals(declared), declared);
        server.verify();
    }
}
