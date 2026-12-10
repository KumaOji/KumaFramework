package com.kuma.cloud.lab.javacore.basics;

import java.util.Scanner;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 使用 Scanner 从两行文本中读取姓名和年龄。 */
public class ConsoleInputLesson {
    public static void main(String[] args) {
        // 单独运行这个 main 时，Scanner 从终端键盘读取。每项输入后按回车。
        System.out.println("请依次输入姓名和整数年龄，每项占一行：");
        try (Scanner input = new Scanner(System.in)) {
            System.out.println(readGreeting(input));
        }
    }

    static void run() {
        System.out.println("--- Scanner 基础：读取文本与整数 ---");
        // 自动实验把两行固定文本交给 Scanner，读法与键盘输入相同。
        try (Scanner input = new Scanner("Ada\n18\n")) {
            String greeting = readGreeting(input);
            check("读取姓名和年龄后拼接问候", greeting.equals("你好，Ada！你今年 18 岁。"), greeting);
        }
    }

    private static String readGreeting(Scanner input) {
        // nextLine 读完当前整行，姓名里有空格时也能完整保留。
        if (!input.hasNextLine()) {
            throw new IllegalArgumentException("请在第一行输入姓名");
        }
        String name = input.nextLine();

        // hasNextInt 检查接下来的输入能否转成 int。nextInt 读取这个整数。
        if (!input.hasNextInt()) {
            throw new IllegalArgumentException("请在第二行输入整数年龄");
        }
        int age = input.nextInt();
        return "你好，" + name + "！你今年 " + age + " 岁。";
    }
}
