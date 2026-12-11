package com.kuma.cloud.lab.spring.validation;

import org.springframework.core.convert.ConversionFailedException;
import org.springframework.core.convert.TypeDescriptor;
import org.springframework.core.convert.support.DefaultConversionService;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用 TypeDescriptor 转换集合和嵌套 Map，观察元素错误与键冲突。 */
public final class SpringCollectionConversionLesson {
    private SpringCollectionConversionLesson() {}

    public static void main(String[] args) throws NoSuchFieldException {
        var conversion = new DefaultConversionService();
        var strings = TypeDescriptor.collection(List.class, TypeDescriptor.valueOf(String.class));
        var integers = TypeDescriptor.collection(List.class, TypeDescriptor.valueOf(Integer.class));

        List<String> input = List.of("8", "0", "25");
        var raw = conversion.convert(input, List.class);
        check("只提供 List.class 时仍得到字符串元素",
                input.equals(raw), raw);

        Object converted = conversion.convert(input, strings, integers);
        check("提供目标元素描述后，列表各项按 String 到 Integer 转换",
                List.of(8, 0, 25).equals(converted) && input.equals(List.of("8", "0", "25")), converted);

        List<String> invalid = List.of("8", "bad", "25");
        boolean supported = conversion.canConvert(strings, integers);
        try {
            conversion.convert(invalid, strings, integers);
            throw new IllegalStateException("无法把 bad 转成整数");
        } catch (ConversionFailedException failure) {
            check("类型组合可转换，仍可能在处理具体元素时失败，输入列表保持不变",
                    supported && failure.getMostSpecificCause() instanceof NumberFormatException
                            && invalid.equals(List.of("8", "bad", "25")), failure.getMostSpecificCause().getMessage());
        }

        checkNestedConversion(conversion);
    }

    private static void checkNestedConversion(DefaultConversionService conversion) throws NoSuchFieldException {
        var sourceType = new TypeDescriptor(ReportTypes.class.getDeclaredField("source"));
        var targetType = new TypeDescriptor(ReportTypes.class.getDeclaredField("target"));
        var input = new LinkedHashMap<String, List<String>>();
        input.put("1", List.of("8", "25"));
        input.put("2", List.of("0"));

        var converted = conversion.convert(input, sourceType, targetType);
        check("从字段签名取得 Map 的键类型和嵌套列表元素类型",
                Map.of(1, List.of(8, 25), 2, List.of(0)).equals(converted), converted);

        input.put("01", List.of("42"));
        var merged = conversion.convert(input, sourceType, targetType);
        check("两个字符串键转换为同一个整数，后遍历的值覆盖此前的值",
                input.size() == 3 && Map.of(1, List.of(42), 2, List.of(0)).equals(merged), merged);

        var invalid = Map.of("2", List.of("8", "bad"));
        try {
            conversion.convert(invalid, sourceType, targetType);
            throw new AssertionError("嵌套列表中的非法整数应导致转换失败");
        } catch (ConversionFailedException failure) {
            var failedTarget = failure.getTargetType();
            check("嵌套转换失败时，异常保留出错元素与目标类型",
                    "bad".equals(failure.getValue()) && failedTarget.getType() == Integer.class
                            && failure.getMostSpecificCause() instanceof NumberFormatException,
                    failure.getValue() + " -> " + failedTarget);
        }
    }

    private static final class ReportTypes {
        private Map<String, List<String>> source;
        private Map<Integer, List<Integer>> target;
    }
}
