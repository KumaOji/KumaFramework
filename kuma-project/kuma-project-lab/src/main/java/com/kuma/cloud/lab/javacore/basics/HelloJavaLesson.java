package com.kuma.cloud.lab.javacore.basics;

// package 声明类所在的包。public 类名 HelloJavaLesson 对应文件名 HelloJavaLesson.java。
public class HelloJavaLesson {
    // JVM 从 main 开始执行。static 允许直接调用，void 表示方法没有返回值。
    // String[] args 保存启动程序时传入的命令行参数。这一课可以无参数运行。
    public static void main(String[] args) {
        // 括号里传入双引号包围的字符串。println 输出一行 Hello, Java!，分号结束这条语句。
        // 漏掉分号或把 println 写成 Println，编译器会报错。
        System.out.println("Hello, Java!");
    }
}
