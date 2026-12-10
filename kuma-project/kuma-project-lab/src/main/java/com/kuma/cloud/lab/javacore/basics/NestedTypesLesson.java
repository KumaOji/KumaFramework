package com.kuma.cloud.lab.javacore.basics;

import java.util.function.Supplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照静态嵌套类、成员内部类、局部类与匿名类的声明和创建方式。 */
public final class NestedTypesLesson {
    private NestedTypesLesson() {}

    private static final class Notebook {
        private final String title;

        Notebook(String title) {
            this.title = title;
        }

        static final class Version {
            int number() {
                return 1;
            }
        }

        final class Page {
            String label() {
                // Notebook.this 取当前 Page 所属的外部实例。
                return Notebook.this.title + " / 页";
            }
        }

        String localLabel(int pageNumber) {
            // 局部类定义在方法体内，可以读取当前方法里保持不再赋值的参数。
            class PageLabel {
                String text() {
                    return "第 " + pageNumber + " 页";
                }
            }
            return new PageLabel().text();
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 嵌套类型：静态嵌套类、内部类、局部类和匿名类 ---");
        // 静态嵌套类可以用外部类型名创建。成员内部类用具体的外部对象创建。
        Notebook.Version version = new Notebook.Version();
        Notebook notebook = new Notebook("Java");
        Notebook.Page page = notebook.new Page();
        check("对照两种嵌套类的创建方式", version.number() == 1 && page.label().equals("Java / 页"), page.label());

        check("局部类读取当前方法参数", notebook.localLabel(3).equals("第 3 页"), notebook.localLabel(3));

        // new 后直接写类体，声明并创建一个匿名的 Supplier 实现。
        Supplier<String> label = new Supplier<>() {
            @Override
            public String get() {
                return page.label();
            }
        };
        check("通过接口引用调用匿名类方法", label.get().equals("Java / 页"), label.get());
    }
}
