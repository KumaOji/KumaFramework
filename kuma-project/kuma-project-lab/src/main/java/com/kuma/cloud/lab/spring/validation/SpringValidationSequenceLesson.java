package com.kuma.cloud.lab.spring.validation;

import jakarta.validation.GroupSequence;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 通过 Spring 校验适配器，对照并列校验组与会短路的分组顺序。 */
public final class SpringValidationSequenceLesson {
    private SpringValidationSequenceLesson() {}

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LocalValidatorFactoryBean.class)) {
            var validator = context.getBean(LocalValidatorFactoryBean.class);
            var incomplete = new Enrollment("", 0);
            var unordered = errors(validator, incomplete, Required.class, Capacity.class);
            check("同时指定两个普通组时，标题和容量都被检查",
                    unordered.equals(List.of("seats=Min", "title=NotBlank")), unordered);

            var stopped = errors(validator, incomplete, EnrollmentChecks.class);
            check("顺序中的必填组失败时跳过容量组",
                    stopped.equals(List.of("title=NotBlank")), stopped);

            var capacityOnly = errors(validator, new Enrollment("Spring", 0), EnrollmentChecks.class);
            var valid = errors(validator, new Enrollment("Spring", 12), EnrollmentChecks.class);
            check("必填组通过后检查容量，两组都满足时校验通过",
                    capacityOnly.equals(List.of("seats=Min")) && valid.isEmpty(), List.of(capacityOnly, valid));
        }
    }

    private static List<String> errors(LocalValidatorFactoryBean validator, Enrollment enrollment, Class<?>... groups) {
        var result = new BeanPropertyBindingResult(enrollment, "enrollment");
        validator.validate(enrollment, result, (Object[]) groups);
        return result.getFieldErrors().stream().map(error -> error.getField() + "=" + error.getCode()).sorted().toList();
    }

    interface Required {}

    interface Capacity {}

    @GroupSequence({Required.class, Capacity.class})
    interface EnrollmentChecks {}

    public record Enrollment(@NotBlank(groups = Required.class) String title,
                             @Min(value = 1, groups = Capacity.class) int seats) {}
}
