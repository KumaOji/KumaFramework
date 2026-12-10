package com.kuma.cloud.lab.javacore.reflect;

import java.lang.reflect.Method;
import java.lang.reflect.ParameterizedType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用反射观察泛型擦除、声明签名和桥接方法。 */
public final class GenericReflectionLesson {
    private GenericReflectionLesson() {}

    private record Payload(List<String> names) {}

    private static final class TitleSupplier implements Supplier<String> {
        @Override
        public String get() {
            return "Java";
        }
    }

    public static void main(String[] args) {
        var names = new ArrayList<String>();
        var scores = new ArrayList<Integer>();
        // 泛型参数会约束源码中的读写。运行时这两个对象都是 ArrayList，getClass 无法区分元素类型。
        check("两个实例的运行时类相同", names.getClass().equals(scores.getClass()), names.getClass().getName());

        // 运行时实例没有元素类型标签，但声明的泛型签名可供框架读取，例如 record 组件上的 List<String>。
        var component = Payload.class.getRecordComponents()[0];
        var signature = component.getGenericType();
        check("原始类型为 List，声明的类型参数仍可读出 String",
                component.getType() == List.class && signature instanceof ParameterizedType parameterized
                        && Arrays.equals(parameterized.getActualTypeArguments(), new Object[]{String.class}), signature);

        // Supplier<T>.get 擦除后返回 Object。编译器生成桥接方法，把该调用转给返回 String 的实现。
        Method bridge = Arrays.stream(TitleSupplier.class.getDeclaredMethods())
                .filter(Method::isBridge)
                .findFirst().orElseThrow();
        Supplier<String> supplier = new TitleSupplier();
        check("桥接方法保留通过泛型接口调用实现类的行为",
                bridge.getName().equals("get") && bridge.getReturnType() == Object.class && supplier.get().equals("Java"),
                bridge);
    }
}
