package com.kuma.cloud.lab.javacore.reflect;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 使用 ClassValue 按运行时类型缓存反射得到的元数据。 */
public final class ClassValueLesson {
    private ClassValueLesson() {}

    private record Book(String title, int pages) {}
    private record Learner(String name) {}

    public static void main(String[] args) {
        var computations = new AtomicInteger();
        ClassValue<List<String>> componentNames = new ClassValue<>() {
            @Override
            protected List<String> computeValue(Class<?> type) {
                // 实际缓存计算只读类型元数据。计数器用来证明本次顺序实验何时重新计算。
                computations.incrementAndGet();
                if (!type.isRecord()) {
                    return List.of();
                }
                return Arrays.stream(type.getRecordComponents()).map(RecordComponent::getName).toList();
            }
        };

        // 先使用两个不同实例，再比较它们所属的 Class。缓存键不是实例数据。
        List<String> first = componentNames.get(new Book("Java", 42).getClass());
        List<String> second = componentNames.get(new Book("Spring", 66).getClass());
        check("两个 Book 实例共享同一份类型元数据",
                first == second && first.equals(List.of("title", "pages")) && computations.get() == 1, first);

        List<String> learner = componentNames.get(Learner.class);
        componentNames.remove(Book.class);
        List<String> recalculated = componentNames.get(Book.class);
        check("删除 Book 缓存只让 Book 重算，Learner 继续复用",
                learner.equals(List.of("name")) && learner == componentNames.get(Learner.class)
                        && recalculated.equals(first) && computations.get() == 3, computations.get());
    }
}
