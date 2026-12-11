package com.kuma.cloud.lab.javacore.reflect;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照动态类名的类型校验和已有对象的运行时转型。 */
public final class ClassTypeCheckLesson {
    private ClassTypeCheckLesson() {}

    private interface Renderer {
        String render(String title);
    }

    private static final class PlainRenderer implements Renderer {
        @Override
        public String render(String title) {
            return "[" + title + "]";
        }
    }

    public static void main(String[] args) throws ReflectiveOperationException {
        // 类名来自实验内置样例。先检查类，再调用构造器。
        Class<?> loaded = load(PlainRenderer.class.getName());
        Class<? extends Renderer> rendererType = loaded.asSubclass(Renderer.class);
        Renderer renderer = rendererType.getDeclaredConstructor().newInstance();
        check("asSubclass 校验类实现了 Renderer，并保留原来的 Class 对象",
                rendererType == loaded && renderer.render("Java").equals("[Java]"), rendererType.getSimpleName());

        check("isAssignableFrom 的接收者是目标类型，参数是待检查类型",
                Renderer.class.isAssignableFrom(rendererType) && !rendererType.isAssignableFrom(Renderer.class),
                List.of(Renderer.class.getSimpleName(), rendererType.getSimpleName()));

        Class<?> incompatible = load(String.class.getName());
        try {
            incompatible.asSubclass(Renderer.class);
            throw new IllegalStateException("String 没有实现 Renderer");
        } catch (ClassCastException expected) {
            check("不兼容的类在查找构造器之前就被拒绝",
                    !Renderer.class.isAssignableFrom(incompatible), incompatible.getName());
        }

        Object selected = renderer;
        Renderer checked = Renderer.class.cast(selected);
        check("Class.cast 校验已有对象，成功后仍是同一个引用",
                Renderer.class.isInstance(selected) && checked == selected, checked.render("Spring"));
    }

    private static Class<?> load(String name) throws ClassNotFoundException {
        return Class.forName(name, false, ClassTypeCheckLesson.class.getClassLoader());
    }
}
