package com.kuma.cloud.lab.javacore.jvm;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 记录类与实例的初始化顺序，再用两个类加载器定义同名类型。 */
public final class ClassLoadingLesson {
    // 静态块、实例初始化块和构造器按执行顺序追加事件。
    private static final List<String> EVENTS = new ArrayList<>();
    private static class Parent {
        // 类首次初始化时执行 static 块。下面两个动作则随每个新对象执行。
        static { EVENTS.add("parent-static"); }
        { EVENTS.add("parent-instance"); }
        Parent() { EVENTS.add("parent-constructor"); }
    }
    private static final class Child extends Parent {
        // final 基本类型字段由常量表达式初始化，编译器可以把 7 直接写进调用代码。
        static final int CONSTANT = 7;
        static { EVENTS.add("child-static"); }
        { EVENTS.add("child-instance"); }
        Child() { EVENTS.add("child-constructor"); }
    }

    public static void run() throws Exception {
        System.out.println("--- 类加载：加载与初始化、双亲委派、类身份 ---");
        EVENTS.clear();
        // 嵌套类的二进制名称使用 $，用于 Class.forName 按名称查找。
        String name = ClassLoadingLesson.class.getName() + "$Child";
        ClassLoader application = ClassLoadingLesson.class.getClassLoader();
        // 第二个参数 false 允许获取 Class 对象，同时暂缓类初始化，所以事件列表仍为空。
        Class<?> loaded = Class.forName(name, false, application);
        check("Class.forName initialize=false", EVENTS.isEmpty(), EVENTS);
        int constant = Child.CONSTANT;
        check("编译期常量不触发初始化", constant == 7 && EVENTS.isEmpty(), EVENTS);
        // 主动初始化 Child，此时先执行父类静态块，再执行子类静态块。
        Class.forName(name, true, application);
        check("父类先于子类初始化", EVENTS.equals(List.of("parent-static", "child-static")), EVENTS);
        // 每次创建对象都按父类实例初始化块、父类构造器、子类实例初始化块、子类构造器的顺序执行。
        new Child();
        new Child();
        check("static 仅一次、实例初始化每次执行", EVENTS.equals(List.of("parent-static", "child-static",
                "parent-instance", "parent-constructor", "child-instance", "child-constructor",
                "parent-instance", "parent-constructor", "child-instance", "child-constructor")), EVENTS);
        // 初始化前后是同一个 Class。接下来沿父加载器引用向上打印加载器链。
        check("重复加载返回同一 Class", loaded == Class.forName(name, false, application), loaded.getName());
        for (ClassLoader current = application; current != null; current = current.getParent())
            System.out.println("loader=" + current.getClass().getName());
        // getClassLoader() 用 null 表示引导类加载器 bootstrap。
        check("核心 String 由 bootstrap 加载", String.class.getClassLoader() == null, "bootstrap (null)");
        String isolatedName = LoaderIdentityPayload.class.getName();
        // 用自定义加载器定义同名类。JVM 的类型身份由二进制名称和定义它的加载器共同决定。
        Class<?> isolated = new IsolatedLoader(application, isolatedName).loadClass(isolatedName);
        check("同名类 + 不同 defining loader = 不同类型", isolated.getName().equals(isolatedName)
                && isolated != LoaderIdentityPayload.class
                && !LoaderIdentityPayload.class.isAssignableFrom(isolated), isolated.getClassLoader());
        check("自定义加载器仍对 java.lang.String 委派", isolated.getClassLoader().loadClass("java.lang.String") == String.class, true);
        System.out.println("仅对实验 payload 定向加载字节码，其余类型沿用默认双亲委派；加载不等于初始化。");
    }

    private static final class IsolatedLoader extends ClassLoader {
        // 只对这个名称走自定义定义流程，其他类型沿用父类的加载流程。
        private final String isolatedName;
        IsolatedLoader(ClassLoader parent, String isolatedName) { super(parent); this.isolatedName = isolatedName; }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            // 在加载锁内先查再定义，避免并发重复定义同一个类。
            synchronized (getClassLoadingLock(name)) {
                if (!name.equals(isolatedName)) return super.loadClass(name, resolve);
                Class<?> type = findLoadedClass(name);
                if (type == null) {
                    // 把包名中的点转换为资源路径中的斜杠，从父加载器可见的资源读取字节码。
                    try (InputStream input = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                        if (input == null) throw new ClassNotFoundException(name);
                        byte[] bytes = input.readAllBytes();
                        // 由当前加载器定义这个 Class。字节仍来自同一个 .class 资源。
                        type = defineClass(name, bytes, 0, bytes.length);
                    } catch (IOException ex) { throw new ClassNotFoundException(name, ex); }
                }
                // resolve 为 true 时执行链接。类初始化有自己的触发条件。
                if (resolve) resolveClass(type);
                return type;
            }
        }
    }
}

// 使用顶层类作为实验对象，避免实验同时涉及跨加载器的外部类和巢成员访问关系。
final class LoaderIdentityPayload {}
