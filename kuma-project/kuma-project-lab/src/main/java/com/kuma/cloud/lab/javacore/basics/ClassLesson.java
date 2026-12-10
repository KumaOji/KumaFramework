package com.kuma.cloud.lab.javacore.basics;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 从类声明开始，练习创建对象、调用构造器和操作实例字段。 */
public final class ClassLesson {
    private ClassLesson() {}

    private static final class Counter {
        private final String title;
        private int count;

        // 无参构造器用 this(...) 委托给同一个类的另一个构造器。
        Counter() {
            this("默认计数器");
        }

        Counter(String title) {
            // this.title 是当前对象的字段，右边的 title 是构造器形参。
            this.title = title;
        }

        Counter(String title, int count) {
            this(title);
            updateCount(count);
        }

        String getTitle() {
            return title;
        }

        int getCount() {
            return count;
        }

        void setCount(int count) {
            updateCount(count);
        }

        private void updateCount(int count) {
            // 字段是 private，构造和修改都经过同一处校验。
            if (count < 0) {
                throw new IllegalArgumentException("计数不能小于 0");
            }
            this.count = count;
        }

        void increment() {
            count++;
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 类与对象：字段、构造器、this、getter 和 setter ---");
        // new 创建实例。由调用时传入的参数决定使用哪个构造器。
        Counter first = new Counter();
        Counter second = new Counter("练习次数", 10);
        // first 的 count 在声明和构造器中都没有赋值，实例 int 字段从默认值 0 开始。
        check("无参构造器委托给另一个构造器", first.getTitle().equals("默认计数器") && first.getCount() == 0,
                first.getTitle() + " / " + first.getCount());

        // setter 更新当前对象的状态，getter 读取状态。另一实例有独立的 count。
        first.setCount(3);
        first.increment();
        check("两个实例各自保存字段值",
                first.getCount() == 4 && second.getCount() == 10 && second.getTitle().equals("练习次数"),
                first.getCount() + " / " + second.getCount());

        try {
            first.setCount(-1);
            throw new IllegalStateException("负数应该被拒绝");
        } catch (IllegalArgumentException expected) {
            check("封装保证非法赋值后仍保留原值 4", first.getCount() == 4, first.getCount());
        }
    }
}
