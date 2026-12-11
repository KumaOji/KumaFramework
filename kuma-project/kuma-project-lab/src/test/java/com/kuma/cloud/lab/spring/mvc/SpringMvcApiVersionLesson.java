package com.kuma.cloud.lab.spring.mvc;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mock.web.MockServletContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.context.support.AnnotationConfigWebApplicationContext;
import org.springframework.web.servlet.config.annotation.ApiVersionConfigurer;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 通过请求头验证 MVC 默认版本、基线版本和固定版本映射。 */
public final class SpringMvcApiVersionLesson {
    private static final String HEADER = "API-Version";
    private static final String PATH = "/lesson/catalog";

    private SpringMvcApiVersionLesson() {}

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigWebApplicationContext()) {
            context.setServletContext(new MockServletContext());
            context.register(LessonConfig.class);
            context.refresh();

            var mvc = MockMvcBuilders.webAppContextSetup(context).build();
            verify(mvc, null, "catalog-v1");
            verify(mvc, "2.0", "catalog-v2");
            verify(mvc, "2.1", "catalog-v2");
            verify(mvc, "2.2", "catalog-v2.2");
            var invalid = mvc.perform(get(PATH).header(HEADER, "3.0")).andReturn();
            check("未列入支持版本的请求返回 400", invalid.getResponse().getStatus() == 400,
                    invalid.getResponse().getStatus());
        }
    }

    private static void verify(MockMvc mvc, String version, String expected) throws Exception {
        var request = get(PATH);
        if (version != null) {
            request.header(HEADER, version);
        }
        var response = mvc.perform(request).andReturn().getResponse();
        String body = response.getContentAsString();
        check("请求版本命中预期的处理方法",
                response.getStatus() == 200 && expected.equals(body), List.of(String.valueOf(version), body));
    }

    @Configuration
    @EnableWebMvc
    static class LessonConfig implements WebMvcConfigurer {
        @Override
        public void configureApiVersioning(ApiVersionConfigurer configurer) {
            configurer.useRequestHeader(HEADER).setDefaultVersion("1.0")
                    .addSupportedVersions("1.0", "2.0", "2.1", "2.2");
        }

        @Bean
        CatalogController catalogController() {
            return new CatalogController();
        }
    }

    @RestController
    static class CatalogController {
        @GetMapping(path = PATH, version = "1.0")
        String legacy() {
            return "catalog-v1";
        }

        @GetMapping(path = PATH, version = "2.0+")
        String baseline() {
            return "catalog-v2";
        }

        @GetMapping(path = PATH, version = "2.2")
        String exact() {
            return "catalog-v2.2";
        }
    }
}
