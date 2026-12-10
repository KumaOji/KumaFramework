package com.kuma.cloud.lab.concurrent.lock;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.StampedLock;

import static com.kuma.cloud.lab.support.LabExperimentSupport.await;
import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 对照读锁升级失败、升级成功以及写锁降级后的戳。 */
public final class StampedLockConversionLesson {
    private StampedLockConversionLesson() {}

    public static void main(String[] args) throws Exception {
        var lock = new StampedLock();
        int[] seats = {4};
        workers(1, pool -> {
            var reading = new CountDownLatch(1);
            var releaseReader = new CountDownLatch(1);
            long stamp = lock.readLock();
            var reader = pool.submit(() -> {
                long other = lock.readLock();
                try {
                    int observed = seats[0];
                    reading.countDown();
                    await(releaseReader);
                    return observed;
                } finally {
                    lock.unlockRead(other);
                }
            });
            try {
                await(reading);
                long blocked = lock.tryConvertToWriteLock(stamp);
                if (blocked != 0) {
                    stamp = blocked;
                }
                check("还有另一名读者时升级返回 0，原读锁戳仍有效",
                        blocked == 0 && lock.validate(stamp) && lock.getReadLockCount() == 2, blocked);

                releaseReader.countDown();
                int before = get(reader);
                long upgraded = lock.tryConvertToWriteLock(stamp);
                stamp = upgraded == 0 ? stamp : upgraded;
                check("只剩自己的读锁后，可以用新戳获得写锁",
                        upgraded != 0 && StampedLock.isWriteLockStamp(upgraded) && before == 4, upgraded);
                seats[0]--;

                long downgraded = lock.tryConvertToReadLock(stamp);
                stamp = downgraded == 0 ? stamp : downgraded;
                check("写锁降为读锁后，用返回的读锁戳继续保护读取",
                        downgraded != 0 && StampedLock.isReadLockStamp(downgraded)
                                && !lock.isWriteLocked() && lock.getReadLockCount() == 1 && seats[0] == 3, seats[0]);
            } finally {
                releaseReader.countDown();
                lock.unlock(stamp);
            }
        });
        long available = lock.tryWriteLock(5, TimeUnit.SECONDS);
        try {
            check("释放当前戳后，后续调用能再次取得写锁", available != 0, available != 0);
        } finally {
            if (available != 0) {
                lock.unlockWrite(available);
            }
        }
    }
}
