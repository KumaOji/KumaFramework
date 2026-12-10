package com.kuma.cloud.lab.spring.config;

import org.springframework.expression.EvaluationException;
import org.springframework.expression.ParseException;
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
}
