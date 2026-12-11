package com.kuma.cloud.lab.javacore.text;

import java.nio.charset.StandardCharsets;
import java.text.BreakIterator;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 区分 UTF-16 代码单元、Unicode 码点及编码后的字节。 */
public final class UnicodeTextLesson {
    private UnicodeTextLesson() {}

    public static void main(String[] args) {
        String title = "A🐼中";
        int codePoints = title.codePointCount(0, title.length());
        int bytes = title.getBytes(StandardCharsets.UTF_8).length;
        // 熊猫表情占两个 UTF-16 代码单元。转成 UTF-8 后，A、熊猫表情和中分别占 1、4、3 字节。
        check("同一段文字可计为 4 个代码单元、3 个码点、8 个 UTF-8 字节",
                title.length() == 4 && codePoints == 3 && bytes == 8, title.length() + " / " + codePoints + " / " + bytes);

        // substring 的终点下标按 UTF-16 计算，直接使用码点数量 2 会把代理对切开。
        String broken = title.substring(0, 2);
        int end = title.offsetByCodePoints(0, 2);
        String kept = title.substring(0, end);
        check("按码点换算终点后保留完整的熊猫表情",
                Character.isHighSurrogate(broken.charAt(1)) && kept.equals("A🐼"), kept);

        // 拼写看起来一致时，底层序列也可能不同。NFC 把这两种重音写法归一到同一序列。
        String composed = "é";
        String decomposed = "e\u0301";
        String normalized = Normalizer.normalize(decomposed, Normalizer.Form.NFC);
        check("组合重音与预组字符可在规范化后比较",
                !composed.equals(decomposed) && composed.equals(normalized),
                decomposed.length() + " 个代码单元变为 " + normalized.length());

        // 用户看到的字符可能由多个码点组成。扩展字素边界可以保留组合重音与 ZWJ 表情。
        String display = "e\u0301👩‍💻";
        var boundary = BreakIterator.getCharacterInstance(Locale.ROOT);
        boundary.setText(display);
        var clusters = new ArrayList<String>();
        int clusterStart = boundary.first();
        for (int clusterEnd = boundary.next(); clusterEnd != BreakIterator.DONE; clusterEnd = boundary.next()) {
            clusters.add(display.substring(clusterStart, clusterEnd));
            clusterStart = clusterEnd;
        }
        check("五个码点组成两个显示字符",
                display.codePointCount(0, display.length()) == 5 && clusters.equals(List.of("e\u0301", "👩‍💻")),
                clusters);

        var turkish = Locale.forLanguageTag("tr");
        String localized = "TITLE".toLowerCase(turkish);
        String identifier = "TITLE".toLowerCase(Locale.ROOT);
        check("土耳其语和 Locale.ROOT 的小写规则会产生不同结果",
                localized.equals("tıtle") && identifier.equals("title"), List.of(localized, identifier));

        String street = "straße";
        String uppercase = street.toUpperCase(Locale.GERMAN);
        check("字符串大写转换可能扩展字符，equalsIgnoreCase 不执行这种扩展",
                uppercase.equals("STRASSE") && uppercase.length() == street.length() + 1
                        && !street.equalsIgnoreCase(uppercase), List.of(street, uppercase));
    }
}
