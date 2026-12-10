package com.kuma.cloud.lab.spring.http;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.exc.UnrecognizedPropertyException;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 使用模块已有的 Jackson 3 练习 JSON 的泛型映射和字段兼容性。 */
public final class JacksonJsonLesson {
    private JacksonJsonLesson() {}

    public record Book(String title, Integer rating) {}

    public static void main(String[] args) {
        var compatible = JsonMapper.builder().disable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        String collection = """
                [{"title":"Java","rating":5},{"title":"Spring"}]
                """;

        // List.class 不携带元素类型，默认将 JSON 对象读取为 Map。TypeReference 保留目标泛型签名。
        List<?> raw = compatible.readValue(collection, List.class);
        List<Book> books = compatible.readValue(collection, new TypeReference<List<Book>>() {});
        check("提供元素类型后得到 Book 列表，缺失的包装字段为 null",
                raw.getFirst() instanceof Map<?, ?> && books.equals(List.of(new Book("Java", 5), new Book("Spring", null))),
                books);

        // 树模型可以区分字段没出现和显式 null。映射至这个 Record 后，两者都成为 Java null。
        String absent = "{\"title\":\"Spring\"}";
        String explicitNull = "{\"title\":\"Spring\",\"rating\":null}";
        var absentNode = compatible.readTree(absent).path("rating");
        var nullNode = compatible.readTree(explicitNull).path("rating");
        check("缺失和显式 null 在树模型区分，在当前 DTO 中相等",
                absentNode.isMissingNode() && nullNode.isNull()
                        && compatible.readValue(absent, Book.class).equals(compatible.readValue(explicitNull, Book.class)),
                List.of(absentNode.getClass().getSimpleName(), nullNode.getClass().getSimpleName()));

        // 调用方可以选择容忍生产者增加字段，或要求输入严格符合约定的字段集合。
        String withExtra = "{\"title\":\"Java\",\"rating\":5,\"edition\":2}";
        Book knownFields = compatible.readValue(withExtra, Book.class);
        var strict = JsonMapper.builder().enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES).build();
        try {
            strict.readValue(withExtra, Book.class);
            throw new IllegalStateException("严格模式应该拒绝未知字段");
        } catch (UnrecognizedPropertyException expected) {
            check("兼容模式读取已知字段，严格模式指出未知字段 edition",
                    knownFields.equals(new Book("Java", 5)) && "edition".equals(expected.getPropertyName()),
                    expected.getPropertyName());
        }
    }
}
