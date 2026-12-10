package com.kuma.cloud.lab.javacore.text;

import java.text.Collator;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照语言排序规则、比较强度和可重复使用的排序键。 */
public final class CollatorLesson {
    private CollatorLesson() {}

    public static void main(String[] args) {
        List<String> letters = List.of("z", "ä", "a");
        var english = Collator.getInstance(Locale.ENGLISH);
        var swedish = Collator.getInstance(Locale.forLanguageTag("sv-SE"));
        var englishOrder = letters.stream().sorted(english).toList();
        var swedishOrder = letters.stream().sorted(swedish).toList();
        check("英语将 ä 排在 a 附近，瑞典语将 ä 排在 z 后面",
                englishOrder.equals(List.of("a", "ä", "z")) && swedishOrder.equals(List.of("a", "z", "ä")),
                List.of(englishOrder, swedishOrder));

        var french = Collator.getInstance(Locale.FRENCH);
        french.setStrength(Collator.PRIMARY);
        boolean sameAtPrimary = french.compare("cote", "côté") == 0;
        french.setStrength(Collator.SECONDARY);
        boolean distinguishesAccent = french.compare("cote", "côté") != 0;
        boolean ignoresCase = french.compare("cote", "COTE") == 0;
        check("法语主强度忽略重音，次强度区分重音并忽略大小写",
                sameAtPrimary && distinguishesAccent && ignoresCase,
                List.of(sameAtPrimary, distinguishesAccent, ignoresCase));

        // 排序键只和同一比较器配置生成的键一起使用。
        var z = swedish.getCollationKey("z");
        var umlaut = swedish.getCollationKey("ä");
        check("同一比较器生成的排序键保留瑞典语顺序", z.compareTo(umlaut) < 0, List.of("z", "ä"));
    }
}
