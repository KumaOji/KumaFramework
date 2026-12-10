package com.kuma.cloud.lab.javacore.collections;

import java.util.HashMap;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 equals、hashCode 以及键被修改后对 HashMap 查找的影响。 */
public final class HashKeyLesson {
    private HashKeyLesson() {}

    private record StudyKey(String subject, int lesson) {}

    private static final class MutableKey {
        private int id;

        MutableKey(int id) {
            this.id = id;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof MutableKey key && id == key.id;
        }

        @Override
        public int hashCode() {
            return Integer.hashCode(id);
        }
    }

    public static void main(String[] args) {
        // record 以组件值定义 equals 和 hashCode，两个相等的键可以查到同一条记录。
        StudyKey stored = new StudyKey("Java", 1);
        StudyKey lookup = new StudyKey("Java", 1);
        Map<StudyKey, String> notes = new HashMap<>();
        notes.put(stored, "已完成");
        check("值相同的两个键能访问同一条记录",
                stored != lookup && stored.equals(lookup) && stored.hashCode() == lookup.hashCode()
                        && "已完成".equals(notes.get(lookup)), notes.get(lookup));

        // 反例：插入后改变参与 equals 和 hashCode 的字段。HashMap 的条目仍在，查找却去了别处。
        MutableKey key = new MutableKey(1);
        Map<MutableKey, String> brokenLookup = new HashMap<>();
        brokenLookup.put(key, "第一课");
        check("修改前同值的另一个键能查到记录",
                "第一课".equals(brokenLookup.get(new MutableKey(1))), brokenLookup.values());
        key.id = 2;
        check("键修改后，遍历仍看得到条目，当前 JDK 的 HashMap 查找失败",
                brokenLookup.size() == 1 && brokenLookup.entrySet().iterator().next().getKey() == key
                        && !brokenLookup.containsKey(key), brokenLookup.values());

        // 若业务必须更换键，取出旧条目后用新的不可变键重新插入。值本身仍可单独更新。
        StudyKey replacement = new StudyKey("Java", 2);
        notes.put(replacement, notes.remove(stored));
        check("从旧键移动到新键后，可以稳定查找",
                !notes.containsKey(stored) && "已完成".equals(notes.get(replacement)), notes);
    }
}
