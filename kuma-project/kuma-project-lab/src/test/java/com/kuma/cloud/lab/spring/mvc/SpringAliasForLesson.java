package com.kuma.cloud.lab.spring.mvc;

import org.springframework.core.annotation.AliasFor;
import org.springframework.core.annotation.AnnotationConfigurationException;
import org.springframework.core.annotation.MergedAnnotations;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 对照 Java 原生反射和 Spring 合并组合注解后的请求映射。 */
public final class SpringAliasForLesson {
    private static final String PATH = "/lesson/composed";
    private static final String DEFAULT_PATH = "/lesson/composed-default";

    private SpringAliasForLesson() {}

    public static void main(String[] args) throws Exception {
        var endpoint = LessonController.class.getDeclaredMethod("lesson");
        LessonGet original = endpoint.getAnnotation(LessonGet.class);
        var annotations = MergedAnnotations.from(endpoint);
        LessonGet merged = annotations.get(LessonGet.class).synthesize();
        var mappingAnnotation = annotations.get(RequestMapping.class);
        RequestMapping mapping = mappingAnnotation.synthesize();
        check("原生反射读取声明值，Spring 合并后同步别名并覆盖元注解路径",
                original.value().length == 0 && List.of(original.route()).equals(List.of(PATH))
                        && List.of(merged.value()).equals(List.of(PATH))
                        && List.of(mapping.path()).equals(List.of(PATH))
                        && List.of(mapping.method()).equals(List.of(RequestMethod.GET)), List.of(mapping.path()));

        var declaredMeta = LessonGet.class.getDeclaredAnnotation(RequestMapping.class);
        var nonMergedPaths = List.of(mappingAnnotation.withNonMergedAttributes().getStringArray("path"));
        check("原生反射和非合并视图保留元注解声明的路径",
                endpoint.getDeclaredAnnotation(RequestMapping.class) == null
                        && nonMergedPaths.equals(List.of(DEFAULT_PATH))
                        && nonMergedPaths.equals(List.of(declaredMeta.path())), nonMergedPaths);

        var emptyEndpoint = LessonController.class.getDeclaredMethod("emptyPathLesson");
        var emptyAlias = emptyEndpoint.getDeclaredAnnotation(LessonGet.class);
        var emptyPaths = List.of(MergedAnnotations.from(emptyEndpoint).get(RequestMapping.class).getStringArray("path"));
        check("未指定别名时，别名的空数组默认值仍覆盖元注解路径",
                emptyAlias.value().length == 0 && emptyAlias.route().length == 0 && emptyPaths.isEmpty(), emptyPaths);

        var defaultEndpoint = LessonController.class.getDeclaredMethod("defaultLesson");
        var defaultPaths = List.of(MergedAnnotations.from(defaultEndpoint).get(RequestMapping.class).getStringArray("path"));
        check("组合注解的别名可声明实际需要的默认路径", defaultPaths.equals(List.of(DEFAULT_PATH)), defaultPaths);

        var mvc = MockMvcBuilders.standaloneSetup(new LessonController()).build();
        var response = mvc.perform(get(PATH)).andReturn().getResponse();
        check("MVC 用合并后的组合注解注册 GET 路径",
                response.getStatus() == 200 && "composed".equals(response.getContentAsString()), response.getStatus());
        var rootResponse = mvc.perform(get("/")).andReturn().getResponse();
        check("空的合并路径注册在根路径",
                rootResponse.getStatus() == 200 && "empty path".equals(rootResponse.getContentAsString()),
                List.of(rootResponse.getStatus(), rootResponse.getContentAsString()));
        var defaultResponse = mvc.perform(get(DEFAULT_PATH)).andReturn().getResponse();
        check("MVC 按别名声明的默认路径注册方法",
                defaultResponse.getStatus() == 200 && "default composed".equals(defaultResponse.getContentAsString()),
                defaultResponse.getContentAsString());

        var invalid = ConflictingMappings.class.getDeclaredMethod("invalid");
        boolean rejected = false;
        try {
            MergedAnnotations.from(invalid).get(LessonGet.class).synthesize();
        } catch (AnnotationConfigurationException expected) {
            rejected = true;
        }
        check("两个别名同时填写不同值时，合并注解失败", rejected, rejected);
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @RequestMapping(path = DEFAULT_PATH, method = RequestMethod.GET)
    public @interface LessonGet {
        @AliasFor(annotation = RequestMapping.class, attribute = "path")
        String[] value() default {};

        @AliasFor(annotation = RequestMapping.class, attribute = "path")
        String[] route() default {};
    }

    @Target(ElementType.METHOD)
    @Retention(RetentionPolicy.RUNTIME)
    @RequestMapping(method = RequestMethod.GET)
    public @interface DefaultLessonGet {
        @AliasFor(annotation = RequestMapping.class, attribute = "path")
        String[] route() default {DEFAULT_PATH};
    }

    @RestController
    static class LessonController {
        @LessonGet(route = PATH)
        String lesson() {
            return "composed";
        }

        @LessonGet
        String emptyPathLesson() {
            return "empty path";
        }

        @DefaultLessonGet
        String defaultLesson() {
            return "default composed";
        }
    }

    static class ConflictingMappings {
        @LessonGet(value = "/lesson/left", route = "/lesson/right")
        void invalid() {}
    }
}
