package com.kuma.cloud.lab.javacore.jvm;

import java.io.IOException;
import java.io.InputStream;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 演示失败后的类初始化状态、类身份和线程上下文加载器。 */
final class LoaderExperiments {
    private static final AtomicInteger ATTEMPTS = new AtomicInteger();
    private static final class Broken {
        // 故意让静态初始化失败。用计数器观察后续请求会不会再次执行它。
        static { fail(); }
        private static void fail() { ATTEMPTS.incrementAndGet(); throw new IllegalArgumentException("initialization failure"); }
    }

    static void failure() throws Exception {
        System.out.println("--- 类加载：初始化失败与错误状态 ---");
        ClassLoader loader = LoaderExperiments.class.getClassLoader();
        String name = LoaderExperiments.class.getName() + "$Broken";
        // 第一个 forName 只加载。把 initialize 改成 true 后，才会执行 Broken 的静态块。
        Class.forName(name, false, loader);
        check("仅加载未执行失败的 static", ATTEMPTS.get() == 0, ATTEMPTS.get());
        try { Class.forName(name, true, loader); throw new IllegalStateException("Expected initialization failure"); }
        catch (ExceptionInInitializerError expected) {
            check("首次初始化保留原始 cause", expected.getCause() instanceof IllegalArgumentException, expected.getCause().getMessage());
        }
        // 失败后这个 Class 在当前加载器中处于错误状态，第二次请求初始化会直接失败。
        try { Class.forName(name, true, loader); throw new IllegalStateException("Expected erroneous class state"); }
        catch (NoClassDefFoundError expected) {
            check("同一加载器不重试失败的初始化", ATTEMPTS.get() == 1, "NoClassDefFoundError; attempts=" + ATTEMPTS.get());
        }
        System.out.println("此处 class 文件存在；NoClassDefFoundError 来自先前初始化失败。每次实验请启动新 JVM。");
    }

    static void identity() throws Exception {
        System.out.println("--- 类加载：定向隔离、默认委派与类身份 ---");
        String name = RuntimePayload.class.getName();
        ClassLoader parent = LoaderExperiments.class.getClassLoader();
        ClassLoader first = new PayloadLoader(parent, name), second = new PayloadLoader(parent, name);
        // 两个加载器用相同字节各自定义类。JVM 用类名和定义加载器一起确定类型身份。
        Class<?> left = first.loadClass(name), right = second.loadClass(name);
        check("同一加载器缓存同一 Class", left == first.loadClass(name), left.getName());
        check("同名类由不同加载器定义后不兼容", left != right && !left.isAssignableFrom(right), left.getName());
        check("核心类仍向父加载器委派", first.loadClass("java.lang.String") == String.class, "java.lang.String");
        // 这里另试一个不存在的类名，观察按名称查找失败时的异常。
        try { first.loadClass(name + "Missing"); throw new IllegalStateException("Expected missing class"); }
        catch (ClassNotFoundException expected) { System.out.println("不存在的类 -> ClassNotFoundException (expected)"); }
    }

    static void context() throws Exception {
        System.out.println("--- 类加载：线程上下文加载器与资源查找 ---");
        var folder = Files.createTempDirectory("kuma-loader-");
        var resource = folder.resolve("kuma-runtime-resource.txt");
        Thread current = Thread.currentThread();
        ClassLoader previous = current.getContextClassLoader();
        try {
            Files.writeString(resource, "resource-from-isolated-loader", StandardCharsets.UTF_8);
            // 临时把新目录加入当前线程的上下文加载器，随后通过它显式查找资源。
            try (URLClassLoader isolated = new URLClassLoader(new java.net.URL[] {folder.toUri().toURL()}, previous)) {
                current.setContextClassLoader(isolated);
                try (InputStream input = current.getContextClassLoader().getResourceAsStream(resource.getFileName().toString())) {
                    if (input == null) throw new IllegalStateException("Resource missing");
                    String text = new String(input.readAllBytes(), StandardCharsets.UTF_8);
                    check("显式使用 TCCL 查找隔离资源", text.equals("resource-from-isolated-loader"), text);
                } finally { current.setContextClassLoader(previous); }
            }
            check("finally 恢复原上下文加载器", current.getContextClassLoader() == previous, true);
        } finally {
            current.setContextClassLoader(previous);
            Files.deleteIfExists(resource);
            Files.deleteIfExists(folder);
        }
        System.out.println("TCCL 不会自动改变每次 Class.forName 的加载器；使用它的 API 必须显式遵循相应查找规则。");
    }

    private static final class PayloadLoader extends ClassLoader {
        private final String isolatedName;
        PayloadLoader(ClassLoader parent, String name) { super(parent); isolatedName = name; }
        @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
            // 只对实验类改变加载方式。锁内先查缓存，再定义，避免同一加载器并发重复定义。
            synchronized (getClassLoadingLock(name)) {
                if (!name.equals(isolatedName)) return super.loadClass(name, resolve);
                Class<?> type = findLoadedClass(name);
                if (type == null) try (InputStream input = getParent().getResourceAsStream(name.replace('.', '/') + ".class")) {
                    if (input == null) throw new ClassNotFoundException(name);
                    byte[] bytes = input.readAllBytes();
                    type = defineClass(name, bytes, 0, bytes.length);
                } catch (IOException error) { throw new ClassNotFoundException(name, error); }
                if (resolve) resolveClass(type); // 按调用方要求链接这个类。
                return type;
            }
        }
    }
}

// 使用无依赖的顶层类，让实验集中观察定义加载器对类型身份的影响。
final class RuntimePayload {}
