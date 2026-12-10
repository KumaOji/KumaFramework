package com.kuma.cloud.lab.concurrent;

import java.util.List;
import java.util.concurrent.Phaser;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 将到达阶段与等待阶段分开，观察等待超时后的同步状态。 */
public final class PhaserTimeoutLesson {
    private PhaserTimeoutLesson() {}

    public static void main(String[] args) throws Exception {
        var phaser = new Phaser(2);
        int opening = phaser.arrive();
        boolean timedOut = false;
        try {
            phaser.awaitAdvanceInterruptibly(opening, 50, TimeUnit.MILLISECONDS);
        } catch (TimeoutException expected) {
            timedOut = true;
        }
        check("等待超时后仍在第 0 阶段，之前的到达仍计入该阶段",
                timedOut && phaser.getPhase() == 0 && opening == 0
                        && phaser.getRegisteredParties() == 2 && phaser.getUnarrivedParties() == 1,
                List.of(phaser.getPhase(), phaser.getRegisteredParties(), phaser.getUnarrivedParties()));

        workers(1, pool -> {
            var departure = pool.submit(phaser::arriveAndDeregister);
            int next = phaser.awaitAdvanceInterruptibly(opening, 5, TimeUnit.SECONDS);
            int arrivedPhase = get(departure);
            check("第二方到达并注销后，第一次到达有效，阶段正常推进",
                    next == 1 && arrivedPhase == opening
                            && phaser.getRegisteredParties() == 1 && phaser.getUnarrivedParties() == 1,
                    List.of(arrivedPhase, next, phaser.getRegisteredParties()));
        });
        phaser.arriveAndDeregister();
        check("最后一方注销后阶段器终止", phaser.isTerminated() && phaser.getRegisteredParties() == 0,
                phaser.getRegisteredParties());
    }
}
