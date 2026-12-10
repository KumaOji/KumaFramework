package com.kuma.cloud.lab.javacore.number;

import java.util.List;
import java.util.SplittableRandom;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 固定随机种子和分流顺序，使两个计算分支可以分别复现。 */
public final class SplittableRandomLesson {
    private static final long SEED = 20281209L;

    private SplittableRandomLesson() {}

    public static void main(String[] args) throws Exception {
        var baseline = new SplittableRandom(SEED);
        var baselineJava = baseline.split();
        var baselineSpring = baseline.split();
        List<Integer> expectedJava = sample(baselineJava);
        List<Integer> expectedSpring = sample(baselineSpring);

        var replay = new SplittableRandom(SEED);
        // 先按稳定顺序分流，再将不同生成器分别交给两个任务。
        var java = replay.split();
        var spring = replay.split();
        workers(2, pool -> {
            // 提交顺序可以和分流顺序不同，每个任务仍只推进自己的生成器。
            var springWork = pool.submit(() -> sample(spring));
            var javaWork = pool.submit(() -> sample(java));
            List<Integer> actualJava = get(javaWork);
            List<Integer> actualSpring = get(springWork);
            check("相同种子与分流顺序可重放两个任务的采样",
                    actualJava.equals(expectedJava) && actualSpring.equals(expectedSpring),
                    List.of(actualJava, actualSpring));
        });
    }

    private static List<Integer> sample(SplittableRandom generator) {
        return generator.ints(8, 0, 100).boxed().toList();
    }
}
