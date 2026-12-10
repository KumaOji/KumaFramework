package com.kuma.cloud.lab.javacore.number;

import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.ParsePosition;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照区域数字格式，并练习完整解析而不是只消费数字前缀。 */
public final class LocalizedNumberLesson {
    private LocalizedNumberLesson() {}

    public static void main(String[] args) {
        BigDecimal total = new BigDecimal("1234.50");
        // 数据层保留 BigDecimal，展示时再按读者的区域选择分组符和小数点。
        DecimalFormat germany = format(Locale.GERMANY);
        DecimalFormat us = format(Locale.US);
        String germanText = germany.format(total);
        String americanText = us.format(total);
        check("同一金额按德式和美式格式显示",
                germanText.equals("1.234,50") && americanText.equals("1,234.50"),
                List.of(germanText, americanText));

        // 解析结果也要保持十进制精度，setParseBigDecimal 已在创建格式器时打开。
        BigDecimal parsed = parseWholeNumber(germany, germanText);
        check("德式输入解析回原金额", total.compareTo(parsed) == 0, parsed);

        // 默认解析可能在合法前缀结束处停止。直接取返回值会误接收后面带单位的输入。
        String withUnit = germanText + " kg";
        ParsePosition index = new ParsePosition(0);
        Number prefix = germany.parse(withUnit, index);
        check("默认解析成功读取数字，但其余字符尚未消费",
                prefix instanceof BigDecimal amount && total.compareTo(amount) == 0
                        && index.getIndex() == germanText.length(), index.getIndex() + " / " + withUnit.length());
        try {
            parseWholeNumber(germany, withUnit);
            throw new IllegalStateException("出现多余字符时应该拒绝输入");
        } catch (IllegalArgumentException expected) {
            check("完整解析拒绝粘在金额后的单位", true, expected.getMessage());
        }

        // 完整解析仍可能接收分组符位置写错的文本。JDK 25 的严格模式还能校验分组格式。
        String badGrouping = "12.34,50";
        BigDecimal lenientValue = parseWholeNumber(germany, badGrouping);
        germany.setStrict(true);
        ParsePosition strictIndex = new ParsePosition(0);
        check("宽松模式读出完整金额，严格模式拒绝错误分组",
                total.compareTo(lenientValue) == 0 && germany.parse(badGrouping, strictIndex) == null
                        && strictIndex.getErrorIndex() >= 0, strictIndex.getErrorIndex());
    }

    private static DecimalFormat format(Locale locale) {
        var decimal = new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(locale));
        decimal.setParseBigDecimal(true);
        return decimal;
    }

    private static BigDecimal parseWholeNumber(DecimalFormat format, String text) {
        ParsePosition index = new ParsePosition(0);
        if (format.parse(text, index) instanceof BigDecimal number && index.getIndex() == text.length()) {
            return number;
        }
        throw new IllegalArgumentException("无法完整解析数字 " + text);
    }
}
