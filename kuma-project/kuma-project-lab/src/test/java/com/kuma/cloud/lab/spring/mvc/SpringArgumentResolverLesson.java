package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.MethodParameter;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.support.WebDataBinderFactory;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.method.support.HandlerMethodArgumentResolver;
import org.springframework.web.method.support.ModelAndViewContainer;
import tools.jackson.databind.json.JsonMapper;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.regex.Pattern;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 将指定请求头解析成强类型控制器参数，保留其他参数的默认绑定流程。 */
public final class SpringArgumentResolverLesson {
    private static final String PATH = "/lesson/edition";
    private static final String HEADER = "X-Lesson-Edition";

    private SpringArgumentResolverLesson() {}

    public static void main(String[] args) throws Exception {
        var controller = new CatalogController();
        var mvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new EditionResolver()).build();
        var valid = mvc.perform(get(PATH).header(HEADER, "java-25").queryParam("pages", "42")).andReturn().getResponse();
        var selection = JsonMapper.builder().build().readValue(valid.getContentAsByteArray(), Selection.class);
        check("自定义解析器绑定课程版次，普通查询参数仍由 MVC 转成数字",
                valid.getStatus() == 200 && new Selection("java", 25, 42).equals(selection), selection);

        var missing = mvc.perform(get(PATH).queryParam("pages", "42")).andReturn();
        check("缺少必需请求头，MVC 返回 400",
                missing.getResponse().getStatus() == 400
                        && missing.getResolvedException() instanceof MissingRequestHeaderException failure
                        && HEADER.equals(failure.getHeaderName()), missing.getResponse().getStatus());

        var malformed = mvc.perform(get(PATH).header(HEADER, "java-latest").queryParam("pages", "42")).andReturn();
        check("请求头格式非法时也返回 400，失败请求都未进入控制器方法",
                malformed.getResponse().getStatus() == 400
                        && malformed.getResolvedException() instanceof ServletRequestBindingException
                        && controller.calls == 1, controller.calls);
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.PARAMETER)
    @interface EditionFromHeader {}

    static final class EditionResolver implements HandlerMethodArgumentResolver {
        private static final Pattern EDITION = Pattern.compile("([a-z]+)-([0-9]{1,2})");

        @Override
        public boolean supportsParameter(MethodParameter parameter) {
            return parameter.getParameterType() == Edition.class
                    && parameter.hasParameterAnnotation(EditionFromHeader.class);
        }

        @Override
        public Edition resolveArgument(MethodParameter parameter, ModelAndViewContainer container,
                                       NativeWebRequest request, WebDataBinderFactory binderFactory)
                throws ServletRequestBindingException {
            String header = request.getHeader(HEADER);
            if (header == null) {
                throw new MissingRequestHeaderException(HEADER, parameter);
            }
            var parts = EDITION.matcher(header);
            if (!parts.matches()) {
                throw new ServletRequestBindingException(HEADER + " 必须类似 java-25");
            }
            return new Edition(parts.group(1), Integer.parseInt(parts.group(2)));
        }
    }

    @RestController
    static class CatalogController {
        private int calls;

        @GetMapping(PATH)
        Selection select(@EditionFromHeader Edition edition, @RequestParam("pages") int pages) {
            calls++;
            return new Selection(edition.course(), edition.version(), pages);
        }
    }

    record Edition(String course, int version) {}

    record Selection(String course, int version, int pages) {}
}
