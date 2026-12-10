package com.kuma.cloud.lab.concurrent;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;
import static com.kuma.cloud.lab.support.LabExperimentSupport.workers;

/** 比较列表当前内容与写入前已经创建的快照迭代器。 */
public final class CopyOnWriteListLesson {
    private CopyOnWriteListLesson() {}

    public static void main(String[] args) throws Exception {
        var listeners = new CopyOnWriteArrayList<>(List.of("Java", "Spring"));
        var previous = listeners.iterator();
        workers(1, pool -> get(pool.submit(() -> {
            listeners.remove("Java");
            listeners.add("JDBC");
            return null;
        })));

        var oldValues = new ArrayList<String>();
        previous.forEachRemaining(oldValues::add);
        var currentValues = new ArrayList<String>();
        listeners.iterator().forEachRemaining(currentValues::add);
        check("旧迭代器继续读取快照，新迭代器可见工作线程的更新",
                oldValues.equals(List.of("Java", "Spring"))
                        && currentValues.equals(List.of("Spring", "JDBC")), List.of(oldValues, currentValues));

        var readOnly = listeners.iterator();
        String first = readOnly.next();
        boolean rejected = false;
        try {
            readOnly.remove();
        } catch (UnsupportedOperationException expected) {
            rejected = true;
        }
        check("快照迭代器拒绝 remove，修改需通过列表完成",
                rejected && "Spring".equals(first) && listeners.equals(currentValues), listeners);
    }
}
