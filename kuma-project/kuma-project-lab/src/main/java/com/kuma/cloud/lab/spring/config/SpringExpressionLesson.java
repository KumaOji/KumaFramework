package com.kuma.cloud.lab.spring.config;

import org.springframework.expression.EvaluationException;
import org.springframework.expression.ParseException;
import org.springframework.expression.spel.SpelEvaluationException;
import org.springframework.expression.spel.SpelMessage;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用只读数据上下文练习 SpEL 属性、变量、筛选与缺省值。 */
public final class SpringExpressionLesson {
    private SpringExpressionLesson() {}

    public record Course(String name, int score, Editor editor) {}

    public record Editor(String name) {}

    public static void main(String[] args) {
        var parser = new SpelExpressionParser();
        var java = new Course("Java", 90, null);
        var spring = new Course("Spring", 70, new Editor("Ada"));
        var context = SimpleEvaluationContext.forReadOnlyDataBinding().withRootObject(java).build();
        context.setVariable("passMark", 80);
        context.setVariable("courses", List.of(java, spring));

        // 不带 # 的 score 读根对象属性；#passMark 是通过上下文提供的变量。
        Boolean passed = parser.parseExpression("score >= #passMark").getValue(context, Boolean.class);
        // .?[...] 筛选集合，.![...] 将留下的对象投影为名称。
        Object names = parser.parseExpression("#courses.?[score >= #passMark].![name]").getValue(context);
        check("90 分达标，条件过滤只留下 Java", Boolean.TRUE.equals(passed) && List.of("Java").equals(names), names);

        // ?. 在编辑为空时返回 null。Elvis 运算符 ?: 提供备用文案。
        String editor = parser.parseExpression("editor?.name ?: '待定'").getValue(context, String.class);
        check("根对象缺少编辑时显示待定", "待定".equals(editor), editor);

        checkNullSafeCollections(parser, context);

        try {
            parser.parseExpression("score >=");
            throw new IllegalStateException("不完整的表达式应该无法解析");
        } catch (ParseException expected) {
            check("语法不完整时在解析阶段报错", true, expected.getClass().getSimpleName());
        }
        try {
            parser.parseExpression("unavailable").getValue(context);
            throw new IllegalStateException("不存在的属性在求值时应该失败");
        } catch (EvaluationException expected) {
            check("合法语法读取不存在的属性时在求值阶段报错", true, expected.getClass().getSimpleName());
        }
    }

    private static void checkNullSafeCollections(SpelExpressionParser parser, SimpleEvaluationContext context) {
        var firstPassing = parser.parseExpression("#available?.^[score >= #passMark]?.name ?: '无达标课程'");
        String absent = firstPassing.getValue(context, String.class);
        context.setVariable("available", List.of(new Course("JDBC", 70, null)));
        String noMatch = firstPassing.getValue(context, String.class);
        context.setVariable("available", List.of(new Course("Spring", 81, null), new Course("Java", 90, null)));
        String found = firstPassing.getValue(context, String.class);
        check("安全筛选处理空集合引用和无匹配，存在多个达标项时取第一项",
                "无达标课程".equals(absent) && "无达标课程".equals(noMatch) && "Spring".equals(found),
                List.of(absent, noMatch, found));

        var firstByIndex = parser.parseExpression("#available?.[0]?.name ?: '无课程'");
        context.setVariable("available", null);
        String missingList = firstByIndex.getValue(context, String.class);
        context.setVariable("available", List.of());
        try {
            firstByIndex.getValue(context);
            throw new IllegalStateException("空列表不应有索引 0");
        } catch (SpelEvaluationException expected) {
            check("安全索引能处理 null，访问空列表的索引 0 仍会报错",
                    "无课程".equals(missingList) && expected.getMessageCode() == SpelMessage.COLLECTION_INDEX_OUT_OF_BOUNDS,
                    expected.getMessageCode());
        }
    }
}
