package com.kuma.cloud.lab.spring.ioc;

import org.springframework.core.annotation.MergedAnnotations;

import java.lang.annotation.ElementType;
import java.lang.annotation.Inherited;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.core.annotation.MergedAnnotations.SearchStrategy.DIRECT;
import static org.springframework.core.annotation.MergedAnnotations.SearchStrategy.INHERITED_ANNOTATIONS;
import static org.springframework.core.annotation.MergedAnnotations.SearchStrategy.TYPE_HIERARCHY;

/** 用三种 Spring 注解搜索策略查找父类声明和接口上的组合注解。 */
public final class SpringAnnotationSearchLesson {
    private SpringAnnotationSearchLesson() {}

    @Inherited
    @Retention(RetentionPolicy.RUNTIME)
    @Target({ElementType.TYPE, ElementType.ANNOTATION_TYPE})
    public @interface Track {
        String value();
    }

    @Track("接口进阶")
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.TYPE)
    public @interface AdvancedTrack {}

    @Track("父类基础")
    private static class BaseLesson {}

    @AdvancedTrack
    private interface AdvancedLesson {}

    private static class CatalogLesson extends BaseLesson implements AdvancedLesson {}

    private record Match(String value, Object source, int distance) {}

    public static void main(String[] args) {
        Class<CatalogLesson> target = CatalogLesson.class;
        boolean local = MergedAnnotations.from(target, DIRECT).isPresent(Track.class);
        check("DIRECT 只搜索目标类，目标类没有 Track", !local, local);

        var inherited = MergedAnnotations.from(target, INHERITED_ANNOTATIONS);
        var inheritedValues = inherited.stream(Track.class).map(annotation -> annotation.getString("value")).toList();
        check("INHERITED_ANNOTATIONS 找到父类声明", inheritedValues.equals(List.of("父类基础")), inheritedValues);

        var hierarchy = MergedAnnotations.from(target, TYPE_HIERARCHY);
        var matches = hierarchy.stream(Track.class)
                .map(annotation -> new Match(annotation.getString("value"), annotation.getSource(), annotation.getDistance()))
                .collect(Collectors.toSet());
        // distance 表示经过几层元注解。父类上的直接声明为 0，接口通过 AdvancedTrack 到达 Track 为 1。
        check("TYPE_HIERARCHY 同时找到父类声明和接口的元注解",
                matches.equals(Set.of(new Match("父类基础", BaseLesson.class, 0),
                        new Match("接口进阶", AdvancedLesson.class, 1))), matches);
    }
}
