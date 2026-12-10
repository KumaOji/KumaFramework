package com.kuma.cloud.lab.javacore.basics;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照类成员、实例成员，以及常用访问和成员修饰符。 */
public final class MemberModifiersLesson {
    private MemberModifiersLesson() {}

    private static class Ticket {
        public static final String PREFIX = "LAB";
        private static int issued;
        private final int number;

        // 省略访问修饰符表示包内访问。构造时分配号码，此后 number 的值固定。
        Ticket() {
            number = ++issued;
        }

        static int issuedCount() {
            return issued;
        }

        // 能访问 Ticket 的调用方可以使用 public 成员，final 固定这个方法的实现。
        public final int number() {
            return number;
        }

        // protected 允许同包访问，也让子类可以继承这个方法。
        protected String label() {
            return PREFIX + "-" + number;
        }
    }

    // final 类的继承层次到此为止。它复用父类成员并重写标签方法。
    private static final class GuestTicket extends Ticket {
        @Override
        protected String label() {
            return "来宾 " + super.label();
        }
    }

    public static void main(String[] args) {
        run();
    }

    static void run() {
        System.out.println("--- 修饰符：访问权限、static、实例字段和 final ---");
        int before = Ticket.issuedCount();
        Ticket first = new Ticket();
        Ticket guest = new GuestTicket();
        // static 计数器属于 Ticket，两个实例各自保存分配到的号码。
        check("多个实例共享静态计数，各自保留实例字段",
                Ticket.issuedCount() == before + 2 && first.number() == before + 1 && guest.number() == before + 2,
                first.number() + " / " + guest.number());
        check("子类重用父类标签并添加自己的说明",
                guest.label().equals("来宾 " + Ticket.PREFIX + "-" + guest.number()), guest.label());
    }
}
