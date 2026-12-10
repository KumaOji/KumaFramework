package com.kuma.cloud.lab.javacore.basics;

import java.util.List;

import static java.lang.Math.max;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从源码结构开始，练习包名、导入、标识符和数值字面量。 */
public final class SourceSyntaxLesson {
    private SourceSyntaxLesson() {}

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 源码结构：package、import、标识符和字面量 ---");

        // package 声明所在的包，类的全名由包名和类名组成。
        // 普通 import 可让源码用 List 简称引用 java.util.List。
        List<String> typeNames = List.of(SourceSyntaxLesson.class.getName(), List.class.getName());
        check("包名是类全名的一部分",
                typeNames.equals(List.of("com.kuma.cloud.lab.javacore.basics.SourceSyntaxLesson", "java.util.List")),
                typeNames);

        /*
         * 这是块注释。两个驼峰名称 firstScore 和 secondScore 是变量的标识符。
         * Java 区分大小写，标识符按源码中的拼写引用。
         */
        int firstScore = 80;
        int secondScore = 92;
        // import static 导入 Math.max，所以可以直接写 max(...)。
        int topScore = max(firstScore, secondScore);
        check("静态导入允许直接调用方法名", topScore == 92, topScore);

        // 前缀决定书写时的进制，下面四个 int 保存相同的数值。
        int decimal = 10;
        int binary = 0b1010;
        int octal = 012;
        int hexadecimal = 0xA;
        check("十、二、八、十六进制写法得到同一个整数",
                decimal == binary && decimal == octal && decimal == hexadecimal, hexadecimal);

        double scientific = 1.5e2; // 1.5 乘以 10 的二次方。
        long population = 3_000_000_000L; // 下划线便于读数，L 表示 long 字面量。
        check("科学计数法和 long 字面量", scientific == 150.0 && population > Integer.MAX_VALUE,
                scientific + " / " + population);

        // \n 表示换行，\" 在字符串中写出一个双引号，\\ 表示一个反斜杠。
        String escaped = "\"Java\"\nA\\B";
        check("字符串中的转义字符",
                escaped.charAt(0) == '"' && escaped.charAt(6) == '\n' && escaped.charAt(8) == '\\',
                escaped.lines().toList());
    }
}
