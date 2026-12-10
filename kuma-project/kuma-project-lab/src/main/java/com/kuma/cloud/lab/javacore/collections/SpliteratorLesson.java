package com.kuma.cloud.lab.javacore.collections;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Spliterator;
import java.util.Spliterators;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 Spliterator 如何划分遍历范围并报告特征。 */
public final class SpliteratorLesson {
    private SpliteratorLesson() {}

    public static void main(String[] args) {
        String[] chapters = {"变量", "数组", "集合", "并发"};
        Spliterator<String> remainder = Arrays.spliterator(chapters);
        long totalSize = remainder.getExactSizeIfKnown();
        // 对有顺序的数组，trySplit 返回一个前缀，原对象只剩未分出去的后缀。
        Spliterator<String> prefix = Objects.requireNonNull(remainder.trySplit(), "四项数组应能划分");
        check("数组支持按顺序分段，分段前后元素总数相同",
                prefix.hasCharacteristics(Spliterator.ORDERED | Spliterator.SIZED | Spliterator.SUBSIZED)
                        && totalSize == 4 && prefix.estimateSize() + remainder.estimateSize() == totalSize,
                List.of(prefix.estimateSize(), remainder.estimateSize()));

        var observed = new ArrayList<String>();
        // tryAdvance 处理一项后报告是否成功。随后 forEachRemaining 从当前位置继续。
        boolean advanced = prefix.tryAdvance(observed::add);
        prefix.forEachRemaining(observed::add);
        remainder.forEachRemaining(observed::add);
        check("合并遍历结果保持原顺序，每项只消费一次",
                advanced && observed.equals(List.of(chapters)) && !prefix.tryAdvance(observed::add)
                        && !remainder.tryAdvance(observed::add), observed);

        // 只得到 Iterator 时，封装的 Spliterator 可能无法报告准确长度。未知用 -1 表示，不代表没有元素。
        var unknown = Spliterators.spliteratorUnknownSize(List.of("Spring").iterator(), Spliterator.ORDERED);
        long unknownSize = unknown.getExactSizeIfKnown();
        var remaining = new ArrayList<String>();
        unknown.forEachRemaining(remaining::add);
        check("长度未知的遍历器仍能读到元素",
                unknownSize == -1 && remaining.equals(List.of("Spring")), List.of(unknownSize, remaining));
    }
}
