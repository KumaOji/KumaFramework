package com.kuma.cloud.lab.spring.validation;

import org.springframework.context.support.StaticMessageSource;
import org.springframework.validation.DataBinder;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从校验错误码解析字段专用、类型通用和内置默认消息。 */
public final class SpringValidationMessageCodesLesson {
    private SpringValidationMessageCodesLesson() {}

    public static void main(String[] args) {
        var binder = new DataBinder(new SpringDataBindingLesson.EnrollmentForm(), "enrollment");
        var errors = binder.getBindingResult();
        errors.rejectValue("learner", "required", null, "报名人必填");
        var error = Objects.requireNonNull(errors.getFieldError("learner"));

        var codes = List.of(Objects.requireNonNull(error.getCodes()));
        check("字段错误码依次包括对象和字段、字段、字段类型以及通用码",
                codes.equals(List.of("required.enrollment.learner", "required.learner",
                        "required.java.lang.String", "required")), codes);

        var messages = new StaticMessageSource();
        messages.addMessage("required.enrollment.learner", Locale.ENGLISH, "Enter the learner name.");
        messages.addMessage("required", Locale.ENGLISH, "This field is required.");
        messages.addMessage("required.java.lang.String", Locale.FRENCH, "Ce texte est obligatoire.");

        String english = messages.getMessage(error, Locale.ENGLISH);
        String french = messages.getMessage(error, Locale.FRENCH);
        String fallback = messages.getMessage(error, Locale.GERMAN);
        check("英语选字段模板，法语找不到字段模板时选类型模板",
                english.equals("Enter the learner name.") && french.equals("Ce texte est obligatoire."),
                List.of(english, french));
        check("当前语言找不到任何错误码时使用错误自带的默认消息",
                fallback.equals("报名人必填"), fallback);
    }
}
