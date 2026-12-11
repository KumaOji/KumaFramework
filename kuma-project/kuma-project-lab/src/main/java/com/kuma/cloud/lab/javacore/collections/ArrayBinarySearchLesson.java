package com.kuma.cloud.lab.javacore.collections;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照二分查找命中的下标、未命中的插入位置和区间边界。 */
public final class ArrayBinarySearchLesson {
    private ArrayBinarySearchLesson() {}

    private record Chapter(int number, String title) {}

    public static void main(String[] args) {
        int[] lessonNumbers = {10, 20, 40, 60};
        int hit = Arrays.binarySearch(lessonNumbers, 40);
        int miss = Arrays.binarySearch(lessonNumbers, 30);
        int insertionPoint = -miss - 1;
        check("找到 40 的下标为 2，缺少的 30 也应插入下标 2",
                hit == 2 && miss == -3 && insertionPoint == 2, List.of(hit, miss, insertionPoint));

        // 搜索 [1, 3) 只看 20 和 40，返回值仍使用原数组的下标。
        int rangeHit = Arrays.binarySearch(lessonNumbers, 1, 3, 20);
        int beforeRange = Arrays.binarySearch(lessonNumbers, 1, 3, 10);
        int afterRange = Arrays.binarySearch(lessonNumbers, 1, 3, 60);
        check("区间左端包含、右端排除，未命中时插入位置落在区间边界",
                rangeHit == 1 && beforeRange == -2 && afterRange == -4,
                List.of(rangeHit, -beforeRange - 1, -afterRange - 1));

        Chapter[] chapters = {new Chapter(30, "Spring"), new Chapter(10, "Java"),
                new Chapter(20, "配置"), new Chapter(20, "依赖注入")};
        Comparator<Chapter> byNumber = Comparator.comparingInt(Chapter::number);
        Arrays.sort(chapters, byNumber);
        int matchingChapter = Arrays.binarySearch(chapters, new Chapter(20, "查找键"), byNumber);
        // 比较器只看编号。重复编号时可以找到其中一项，但 API 没有承诺返回第一项。
        check("对象数组按同一比较器排序和查找，两个重复编号中任一项都算命中",
                matchingChapter >= 0 && chapters[matchingChapter].number() == 20,
                List.of(Arrays.asList(chapters), matchingChapter));
    }
}
