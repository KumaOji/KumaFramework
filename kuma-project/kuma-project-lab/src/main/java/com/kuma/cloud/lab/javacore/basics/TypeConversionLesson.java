package com.kuma.cloud.lab.javacore.basics;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照基本类型转换、字符串解析和引用类型转换。 */
public final class TypeConversionLesson {
    private TypeConversionLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 类型转换：扩大、缩小、字符串解析与引用转换 ---");

        // int 可以自动转换成 long，这个例子的 long 也能用 double 精确表示。
        int original = 42;
        long widened = original;
        double decimal = widened;
        check("扩大转换可以隐式进行", widened == 42L && decimal == 42.0, decimal);

        // 用括号写出目标类型。这里小数转 int 时向零截断，int 转 byte 时只保留低 8 位。
        int truncated = (int) -3.75;
        byte lowBits = (byte) 130;
        check("显式强转可能丢失信息",
                truncated == -3 && lowBits == -126, truncated + " / " + lowBits);

        // 先删除首尾空格，再解析十进制整数。String.valueOf 把计算结果变回字符串。
        int parsed = Integer.parseInt(" 42 ".trim());
        String text = String.valueOf(parsed + 1);
        check("数字文本转 int，再把计算结果转回字符串", parsed == 42 && text.equals("43"), text);

        try {
            int invalid = Integer.parseInt("42.5");
            throw new IllegalStateException("预期无法解析成 int，实际得到 " + invalid);
        } catch (NumberFormatException expected) {
            check("格式无效的整数文本抛出 NumberFormatException", true, "42.5");
        }

        // String 可以直接赋给 Object 引用。instanceof 检查对象类型后，再显式转回 String。
        Object reference = "Java";
        check("instanceof 检查引用指向的对象类型", reference instanceof String, reference);
        String recovered = (String) reference;
        check("转回 String 后可调用字符串方法", recovered.length() == 4, recovered.length());
    }
}
