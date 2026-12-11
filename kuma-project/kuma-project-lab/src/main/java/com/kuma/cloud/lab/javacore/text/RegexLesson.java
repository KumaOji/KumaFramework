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

        checkRegion();
    }

    private static void checkRegion() {
        String input = "[ORD-0042] ORD-0100";
        var anchored = Pattern.compile("^ORD-[0-9]{4}$").matcher(input).region(1, 9);
        boolean withinRegion = anchored.matches();
        boolean withinInput = anchored.useAnchoringBounds(false).matches();
        check("默认锚点使用区域边界，关闭后使用整个输入的边界",
                withinRegion && !withinInput, List.of(withinRegion, withinInput));

        var lookbehind = Pattern.compile("(?<=\\[)ORD-[0-9]{4}").matcher(input).region(1, 9);
        boolean opaque = lookbehind.find();
        boolean transparent = lookbehind.useTransparentBounds(true).find();
        check("透明边界让后向断言看到区域外的左括号，匹配下标仍来自原输入",
                !opaque && transparent && lookbehind.start() == 1 && lookbehind.end() == 9,
                List.of(opaque, transparent, lookbehind.regionStart(), lookbehind.regionEnd()));

        var restricted = ORDER_ID.matcher(input).region(1, 9);
        boolean firstMatch = restricted.find();
        boolean secondWithinRegion = restricted.find();
        // find(int) 会先重置匹配器，因此此前设定的区域也会恢复为整段输入。
        boolean outsideOriginalRegion = restricted.find(9);
        check("连续 find 保持区域，find(int) 重置区域后可以读到下一笔订单",
                firstMatch && !secondWithinRegion && outsideOriginalRegion
                        && restricted.regionEnd() == input.length() && "0100".equals(restricted.group("number")),
                List.of(firstMatch, secondWithinRegion, outsideOriginalRegion, restricted.regionEnd()));
    }
}
