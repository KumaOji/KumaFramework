package com.kuma.cloud.lab.javacore.reflect;

import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.lang.reflect.TypeVariable;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照匿名子类签名中保存的具体类型与尚未解析的类型变量。 */
public final class GenericTypeCaptureLesson {
    private GenericTypeCaptureLesson() {}

    private abstract static class TypeToken<T> {
        Type type() {
            var parent = (ParameterizedType) getClass().getGenericSuperclass();
            return parent.getActualTypeArguments()[0];
        }
    }

    private abstract static class ListToken<E> extends TypeToken<List<E>> {}

    private static final class IntegerListToken extends ListToken<Integer> {}

    public static void main(String[] args) {
        Type captured = new TypeToken<Map<String, List<Integer>>>() {}.type();
        check("匿名子类的父类签名保留 Map 键类型和嵌套 List 的元素类型",
                captured instanceof ParameterizedType map && map.getRawType() == Map.class
                        && map.getActualTypeArguments()[0] == String.class
                        && map.getActualTypeArguments()[1] instanceof ParameterizedType list
                        && list.getRawType() == List.class && list.getActualTypeArguments()[0] == Integer.class,
                captured.getTypeName());

        Type inferredAtCallSite = captureListOf("Java");
        check("泛型方法中的匿名子类只记录方法的类型变量 T",
                inferredAtCallSite instanceof ParameterizedType list && list.getRawType() == List.class
                        && list.getActualTypeArguments()[0] instanceof TypeVariable<?> variable
                        && variable.getName().equals("T"), inferredAtCallSite.getTypeName());

        Type leafParent = IntegerListToken.class.getGenericSuperclass();
        Type middleParent = ListToken.class.getGenericSuperclass();
        check("两级继承分别记录 ListToken<Integer> 和 TypeToken<List<E>>",
                leafParent instanceof ParameterizedType leaf && leaf.getRawType() == ListToken.class
                        && leaf.getActualTypeArguments()[0] == Integer.class
                        && middleParent instanceof ParameterizedType middle && middle.getRawType() == TypeToken.class
                        && middle.getActualTypeArguments()[0] instanceof ParameterizedType list
                        && list.getRawType() == List.class
                        && list.getActualTypeArguments()[0].equals(ListToken.class.getTypeParameters()[0]),
                List.of(leafParent.getTypeName(), middleParent.getTypeName()));
    }

    private static <T> Type captureListOf(T sample) {
        // sample 让调用方推断 T。匿名类的声明仍使用泛型方法里定义的 T。
        return new TypeToken<List<T>>() {}.type();
    }
}
