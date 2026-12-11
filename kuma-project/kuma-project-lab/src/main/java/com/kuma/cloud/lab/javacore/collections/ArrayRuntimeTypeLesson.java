package com.kuma.cloud.lab.javacore.collections;

import java.util.Arrays;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照数组引用的声明类型、组件的运行时类型和批量复制失败。 */
public final class ArrayRuntimeTypeLesson {
    private ArrayRuntimeTypeLesson() {}

    public static void main(String[] args) {
        String[] titles = {"Java", "Spring", "JDBC"};
        Object[] alias = titles;
        try {
            alias[0] = 25;
            throw new IllegalStateException("String 数组应该拒绝整数");
        } catch (ArrayStoreException expected) {
            check("把引用赋给 Object[] 变量后，数组仍按 String 检查写入",
                    alias.getClass().getComponentType() == String.class && titles[0].equals("Java"),
                    alias.getClass().getComponentType());
        }

        Object[] independent = Arrays.copyOf(titles, titles.length, Object[].class);
        independent[0] = 25;
        check("指定 Object[] 创建的新数组可以存整数，原数组仍保留标题",
                independent.getClass().getComponentType() == Object.class && Integer.valueOf(25).equals(independent[0])
                        && titles[0].equals("Java"), Arrays.asList(independent));

        Object[] incoming = {"新增标题", 25, "未复制"};
        try {
            System.arraycopy(incoming, 0, titles, 0, incoming.length);
            throw new IllegalStateException("批量复制应该在遇到整数时失败");
        } catch (ArrayStoreException expected) {
            check("arraycopy 遇到类型不匹配时，之前成功复制的前缀已经写入",
                    Arrays.asList(titles).equals(List.of("新增标题", "Spring", "JDBC")), Arrays.asList(titles));
        }
    }
}
