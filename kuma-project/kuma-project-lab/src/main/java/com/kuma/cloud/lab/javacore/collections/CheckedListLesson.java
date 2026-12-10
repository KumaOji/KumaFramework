package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证带类型检查的列表视图把类型错误拦在写入处。 */
public final class CheckedListLesson {
    private CheckedListLesson() {}

    public static void main(String[] args) {
        List<String> source = new ArrayList<>();
        List<String> checked = Collections.checkedList(source, String.class);
        appendFromLegacyCode(checked, "Java");
        boolean rejected = false;
        try {
            appendFromLegacyCode(checked, 25);
        } catch (ClassCastException expected) {
            rejected = true;
        }
        check("通过检查视图写入时，合法元素进入源列表，错误类型当场被拒绝",
                rejected && source.equals(List.of("Java")), source);

        // 旧代码如果仍持有底层列表，就可以绕过视图的写入检查。
        appendFromLegacyCode(source, 25);
        boolean failedOnRead = false;
        try {
            checked.getLast().length();
        } catch (ClassCastException expected) {
            failedOnRead = true;
        }
        check("通过底层列表写入的错误类型，在按 String 读取时才被发现",
                failedOnRead && checked.size() == 2, checked);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void appendFromLegacyCode(List list, Object value) {
        list.add(value);
    }
}
