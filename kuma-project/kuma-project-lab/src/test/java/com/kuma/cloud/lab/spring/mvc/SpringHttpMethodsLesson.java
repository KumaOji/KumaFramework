package com.kuma.cloud.lab.spring.mvc;

import org.apache.catalina.startup.Tomcat;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.DispatcherServlet;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Set;
import java.util.stream.Collectors;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证 MVC 从普通映射派生的 HEAD 和 OPTIONS 行为。 */
public final class SpringHttpMethodsLesson {
    private static final String PATH = "/lesson/methods";
    private static final String PAYLOAD = "lesson catalog";

    private SpringHttpMethodsLesson() {}

    public static void main(String[] args) throws Exception {
        Path working = Files.createTempDirectory("kuma-http-methods-");
        var tomcat = new Tomcat();
        try {
            tomcat.setBaseDir(working.toString());
            tomcat.setPort(0);
            var connector = tomcat.getConnector();
            connector.setProperty("address", "127.0.0.1");
            var servletContext = tomcat.addContext("", working.toString());
            var application = new AnnotationConfigWebApplicationContext();
            application.register(WebConfig.class, CatalogController.class);
            var servlet = new DispatcherServlet(application);
            servlet.setDispatchOptionsRequest(true);
            Tomcat.addServlet(servletContext, "mvc", servlet).setLoadOnStartup(1);
            servletContext.addServletMappingDecoded("/", "mvc");
            tomcat.start();
            verify(URI.create("http://127.0.0.1:" + connector.getLocalPort() + PATH));
        } finally {
            try {
                try {
                    tomcat.stop();
                } finally {
                    tomcat.destroy();
                }
            } finally {
                try (var files = Files.walk(working)) {
                    for (var file : files.sorted(Comparator.reverseOrder()).toList()) {
                        Files.deleteIfExists(file);
                    }
                }
            }
        }
    }

    private static void verify(URI endpoint) throws Exception {
        try (var client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build()) {
            var document = request(client, endpoint, "GET");
            var headers = request(client, endpoint, "HEAD");
            var length = headers.headers().firstValueAsLong(HttpHeaders.CONTENT_LENGTH);
            check("HEAD 复用 GET 处理器，保留响应元数据且没有正文",
                    document.statusCode() == 200 && PAYLOAD.equals(document.body())
                            && headers.statusCode() == 200 && headers.body().isEmpty()
                            && length.orElse(-1) == PAYLOAD.length()
                            && headers.headers().firstValue(HttpHeaders.ETAG).orElse("").equals("\"lesson-v1\"")
                            && document.headers().firstValue(HttpHeaders.CONTENT_TYPE)
                                    .equals(headers.headers().firstValue(HttpHeaders.CONTENT_TYPE)),
                    length.orElse(-1) + " / " + headers.body().length());

            var discovered = request(client, endpoint, "OPTIONS");
            Set<String> allowed = allow(discovered);
            check("OPTIONS 自动列出 GET、HEAD、POST 和 OPTIONS",
                    discovered.statusCode() == 200 && allowed.equals(Set.of("GET", "HEAD", "POST", "OPTIONS")),
                    allowed);

            var unsupported = request(client, endpoint, "DELETE");
            Set<String> allowedOnError = allow(unsupported);
            check("路径存在但 DELETE 未映射时返回 405 和允许的方法",
                    unsupported.statusCode() == 405 && allowedOnError.containsAll(Set.of("GET", "POST"))
                            && !allowedOnError.contains("DELETE"), allowedOnError);
        }
    }

    private static HttpResponse<String> request(HttpClient client, URI endpoint, String method) throws Exception {
        var request = HttpRequest.newBuilder(endpoint).timeout(Duration.ofSeconds(5))
                .method(method, HttpRequest.BodyPublishers.noBody()).build();
        return client.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static Set<String> allow(HttpResponse<?> response) {
        return response.headers().allValues(HttpHeaders.ALLOW).stream().flatMap(value -> Arrays.stream(value.split(",")))
                .map(String::strip).collect(Collectors.toSet());
    }

    @Configuration(proxyBeanMethods = false)
    @EnableWebMvc
    static class WebConfig {}

    @RestController
    static class CatalogController {
        @GetMapping(PATH)
        ResponseEntity<String> catalog() {
            return ResponseEntity.ok().contentType(MediaType.TEXT_PLAIN)
                    .eTag("lesson-v1").body(PAYLOAD);
        }

        @PostMapping(PATH)
        ResponseEntity<Void> submit() {
            return ResponseEntity.noContent().build();
        }
    }
}
