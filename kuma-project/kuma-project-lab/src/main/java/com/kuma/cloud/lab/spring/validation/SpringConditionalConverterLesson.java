package com.kuma.cloud.lab.spring.validation;

import org.springframework.beans.MutablePropertyValues;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.converter.ConditionalGenericConverter;
import org.springframework.core.convert.support.GenericConversionService;
import org.springframework.validation.BindingResult;
import org.springframework.validation.DataBinder;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 让转换器按目标字段注解决定是否启用，用 DataBinder 验证匹配结果。 */
public final class SpringConditionalConverterLesson {
    private SpringConditionalConverterLesson() {}

    public static void main(String[] args) {
        var conversion = new GenericConversionService();
        conversion.addConverter(new CourseCodeConverter());
        var form = new CourseForm();
        var bound = bind(conversion, form, Map.of("course", " java-25 ", "plainCode", " java-25 "));

        // 两个属性的 Java 类型相同，只有一个属性的 TypeDescriptor 包含启用注解。
        check("带注解字段由转换器规范化为 JAVA-25",
                new CourseCode("JAVA", 25).equals(form.getCourse()) && bound.getFieldError("course") == null,
                form.getCourse());
        var plainError = bound.getFieldError("plainCode");
        check("未注解字段没有匹配转换器，保持空值并报告类型错误",
                form.getPlainCode() == null && plainError != null && "typeMismatch".equals(plainError.getCode()),
                plainError == null ? null : plainError.getCode());

        var invalid = bind(conversion, new CourseForm(), Map.of("course", "JAVA-XX")).getFieldError("course");
        check("带注解的字段也会拒绝格式不合法的文本",
                invalid != null && "typeMismatch".equals(invalid.getCode()), invalid == null ? null : invalid.getCode());
    }

    private static BindingResult bind(GenericConversionService conversion, CourseForm form, Map<String, String> values) {
        var binder = new DataBinder(form, "courseForm");
        binder.setConversionService(conversion);
        binder.bind(new MutablePropertyValues(values));
        return binder.getBindingResult();
    }

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.FIELD)
    @interface NormalizeCourseCode {}

    public record CourseCode(String subject, int edition) {}

    public static final class CourseForm {
        @NormalizeCourseCode
        private CourseCode course;
        private CourseCode plainCode;

        public CourseCode getCourse() {
            return course;
        }

        public void setCourse(CourseCode course) {
            this.course = course;
        }

        public CourseCode getPlainCode() {
            return plainCode;
        }

        public void setPlainCode(CourseCode plainCode) {
            this.plainCode = plainCode;
        }
    }

    private static final class CourseCodeConverter implements ConditionalGenericConverter {
        private static final Pattern CODE = Pattern.compile("([A-Z]+)-([0-9]{2})");

        @Override
        public Set<ConvertiblePair> getConvertibleTypes() {
            return Set.of(new ConvertiblePair(String.class, CourseCode.class));
        }

        @Override
        public boolean matches(TypeDescriptor sourceType, TypeDescriptor targetType) {
            return targetType.hasAnnotation(NormalizeCourseCode.class);
        }

        @Override
        public CourseCode convert(Object source, TypeDescriptor sourceType, TypeDescriptor targetType) {
            String normalized = ((String) source).strip().toUpperCase(Locale.ROOT);
            var parts = CODE.matcher(normalized);
            if (!parts.matches()) {
                throw new IllegalArgumentException("课程编号必须类似 JAVA-25");
            }
            return new CourseCode(parts.group(1), Integer.parseInt(parts.group(2)));
        }
    }
}
