package com.kuma.cloud.lab.spring.validation;

import jakarta.validation.Validation;
import jakarta.validation.constraints.NotBlank;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.format.support.DefaultFormattingConversionService;
import org.springframework.validation.BindingResult;
import org.springframework.validation.DataBinder;
import org.springframework.validation.beanvalidation.SpringValidatorAdapter;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用表单数据区分字段转换、约束校验和不可编辑字段。 */
public final class SpringDataBindingLesson {
    private SpringDataBindingLesson() {}

    public static final class EnrollmentForm {
        @NotBlank
        private String learner;
        private LocalDate startDate;
        private String status = "draft";

        public String getLearner() {
            return learner;
        }

        public void setLearner(String learner) {
            this.learner = learner;
        }

        public LocalDate getStartDate() {
            return startDate;
        }

        public void setStartDate(LocalDate startDate) {
            this.startDate = startDate;
        }

        public String getStatus() {
            return status;
        }

        public void setStatus(String status) {
            this.status = status;
        }
    }

    public static void main(String[] args) {
        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var validator = new SpringValidatorAdapter(factory.getValidator());
            var conversion = new DefaultFormattingConversionService();
            conversion.addConverter(String.class, LocalDate.class, LocalDate::parse);

            var draft = new EnrollmentForm();
            BindingResult result = bind(draft, Map.of(
                    "learner", "Ada", "startDate", "2028-02-29", "status", "submitted"), conversion, validator);
            // 允许绑定的表单字段会转换成目标类型。status 由业务更新，通过表单提交时会被抑制。
            check("ISO 日期转成 LocalDate，status 保持草稿",
                    !result.hasErrors() && "Ada".equals(draft.getLearner())
                            && LocalDate.of(2028, 2, 29).equals(draft.getStartDate()) && "draft".equals(draft.getStatus())
                            && List.of(result.getSuppressedFields()).equals(List.of("status")),
                    draft.getStartDate() + " / " + draft.getStatus() + " / " + List.of(result.getSuppressedFields()));

            BindingResult invalid = bind(new EnrollmentForm(), Map.of("learner", " ", "startDate", "2026-02-30"),
                    conversion, validator);
            var dateError = invalid.getFieldError("startDate");
            var learnerError = invalid.getFieldError("learner");
            // 日期无法转换产生绑定错误。空白姓名能绑定为 String，再由 @NotBlank 拒绝。
            check("日期格式错误和姓名约束错误可以区分",
                    dateError != null && learnerError != null
                            && dateError.isBindingFailure() && "typeMismatch".equals(dateError.getCode())
                            && !learnerError.isBindingFailure() && "NotBlank".equals(learnerError.getCode()),
                    invalid.getFieldErrors().stream().map(error -> error.getField() + "=" + error.getCode()).toList());
        }
    }

    private static BindingResult bind(EnrollmentForm form, Map<String, String> values,
                                      DefaultFormattingConversionService conversion, SpringValidatorAdapter validator) {
        // 每次使用新 DataBinder 保存该次绑定结果。先转换字段，再按 Bean Validation 规则校验对象。
        var binder = new DataBinder(form, "enrollmentForm");
        binder.setConversionService(conversion);
        binder.setValidator(validator);
        binder.setAllowedFields("learner", "startDate");
        binder.bind(new MutablePropertyValues(values));
        binder.validate();
        return binder.getBindingResult();
    }
}
