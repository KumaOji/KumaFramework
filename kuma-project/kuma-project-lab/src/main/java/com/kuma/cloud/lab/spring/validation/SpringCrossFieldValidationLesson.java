package com.kuma.cloud.lab.spring.validation;

import jakarta.validation.Constraint;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import jakarta.validation.Payload;
import jakarta.validation.constraints.NotNull;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.FieldError;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.time.LocalDate;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 Bean Validation 的类级约束比较两个属性，并把错误关联到结束日期。 */
public final class SpringCrossFieldValidationLesson {
    private SpringCrossFieldValidationLesson() {}

    @Target(ElementType.TYPE)
    @Retention(RetentionPolicy.RUNTIME)
    @Constraint(validatedBy = DateOrderValidator.class)
    public @interface DateOrder {
        String message() default "结束日期必须晚于开始日期";
        Class<?>[] groups() default {};
        Class<? extends Payload>[] payload() default {};
    }

    @DateOrder
    public record Period(@NotNull LocalDate start, @NotNull LocalDate end) {}

    public static final class DateOrderValidator implements ConstraintValidator<DateOrder, Period> {
        @Override
        public boolean isValid(Period period, ConstraintValidatorContext context) {
            // 缺少日期由字段上的 @NotNull 报告。两项日期皆存在时才比较关系。
            if (period == null || period.start() == null || period.end() == null || period.end().isAfter(period.start())) {
                return true;
            }
            // 约束定义在类上，但这个错误可以定位到用户需要修改的 end 字段。
            context.disableDefaultConstraintViolation();
            context.buildConstraintViolationWithTemplate(context.getDefaultConstraintMessageTemplate())
                    .addPropertyNode("end")
                    .addConstraintViolation();
            return false;
        }
    }

    public static void main(String[] args) {
        try (var context = new AnnotationConfigApplicationContext(LocalValidatorFactoryBean.class)) {
            var validator = context.getBean(LocalValidatorFactoryBean.class);
            LocalDate start = LocalDate.of(2026, 12, 9);
            var valid = validate(validator, new Period(start, start.plusDays(1)));
            var reversed = validate(validator, new Period(start, start.minusDays(1)));
            var missing = validate(validator, new Period(null, start.plusDays(1)));
            check("结束日期在开始之后时校验通过", !valid.hasErrors(), valid.getErrorCount());

            List<FieldError> orderErrors = reversed.getFieldErrors();
            check("日期倒序时类级规则把错误关联到 end",
                    orderErrors.size() == 1 && orderErrors.getFirst().getField().equals("end")
                            && "DateOrder".equals(orderErrors.getFirst().getCode()), orderErrors);

            List<FieldError> requiredErrors = missing.getFieldErrors();
            check("缺少开始日期时仅由 NotNull 报错",
                    requiredErrors.size() == 1 && requiredErrors.getFirst().getField().equals("start")
                            && "NotNull".equals(requiredErrors.getFirst().getCode()), requiredErrors);
        }
    }

    private static BeanPropertyBindingResult validate(LocalValidatorFactoryBean validator, Period period) {
        var result = new BeanPropertyBindingResult(period, "period");
        validator.validate(period, result);
        return result;
    }
}
