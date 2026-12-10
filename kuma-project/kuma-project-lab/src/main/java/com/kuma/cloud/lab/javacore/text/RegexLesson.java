package com.kuma.cloud.lab.javacore.text;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照整段匹配、子串搜索、命名分组和字面量转义。 */
public final class RegexLesson {
    private static final Pattern ORDER_ID = Pattern.compile("ORD-(?<number>\\d{4})");

    private RegexLesson() {}

    public static void main(String[] args) {
        String message = "已登记 ORD-0042，另有 ORD-0100 待处理";
        // Java 字符串里的两个反斜杠交给正则引擎后成为一个。\d{4} 匹配四位数字。
        check("matches 检查整个输入，说明文字不符合订单号的格式",
                ORDER_ID.matcher("ORD-0042").matches() && !ORDER_ID.matcher(message).matches(), message);

        // find 可以依次找出子串。每次成功后，group 才能读取本次匹配的命名分组。
        var matcher = ORDER_ID.matcher(message);
        List<String> numbers = new ArrayList<>();
        while (matcher.find()) {
            numbers.add(matcher.group("number"));
        }
        check("按出现次序提取两个编号，并保留前导零", numbers.equals(List.of("0042", "0100")), numbers);

        // split 接受正则，直接传点号会匹配任意单个字符。Pattern.quote 将分隔符当普通文本。
        String separator = ".";
        List<String> parts = List.of("v1.2.0".split(Pattern.quote(separator)));
        check("按字面点号拆成三段", parts.equals(List.of("v1", "2", "0")), parts);

        // replacement 中的 $ 也有特殊含义。按字面使用含 $ 的替换文本时用 quoteReplacement。
        String replaced = ORDER_ID.matcher(message).replaceAll(Matcher.quoteReplacement("$订单"));
        check("替换文本保留字面量 $", replaced.equals("已登记 $订单，另有 $订单 待处理"), replaced);
    }
}
