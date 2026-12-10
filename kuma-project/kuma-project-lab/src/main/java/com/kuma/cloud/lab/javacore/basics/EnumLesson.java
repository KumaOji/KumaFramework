package com.kuma.cloud.lab.javacore.basics;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用一组固定的任务状态练习枚举常量、字段、方法和 switch。 */
public final class EnumLesson {
    private EnumLesson() {}

    private enum Status {
        NEW("待处理"),
        RUNNING("处理中"),
        DONE("已完成");

        private final String label;

        // 枚举声明中的每个常量在初始化时把自己的文本传给构造器。
        Status(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- enum：常量、values、valueOf 和 switch ---");
        // valueOf 按精确的声明名查找常量。它与直接引用 Status.RUNNING 得到同一个对象。
        Status status = Status.valueOf("RUNNING");
        check("使用 == 比较枚举常量，调用方法读取标签",
                status == Status.RUNNING && status.label().equals("处理中"), status.label());

        // values 返回按声明顺序排列的常量数组，name() 提供声明名。
        List<Status> statuses = List.of(Status.values());
        check("按声明顺序列出枚举值", statuses.getFirst().name().equals("NEW") && statuses.size() == 3, statuses);

        // switch 表达式覆盖这个枚举的所有可能值，每个分支交出一个字符串结果。
        String action = switch (status) {
            case NEW -> "开始";
            case RUNNING -> "等待";
            case DONE -> "归档";
        };
        check("按枚举分支选择操作", action.equals("等待"), action);

        // valueOf 区分大小写，也不会按照显示标签查找。外部输入对应不上声明名时会抛异常。
        try {
            Status.valueOf("running");
            throw new IllegalStateException("小写名称应该被拒绝");
        } catch (IllegalArgumentException expected) {
            check("小写 running 不是枚举的声明名", true, expected.getClass().getSimpleName());
        }
    }
}
