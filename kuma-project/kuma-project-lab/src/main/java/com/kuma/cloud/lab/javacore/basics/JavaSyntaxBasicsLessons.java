package com.kuma.cloud.lab.javacore.basics;

import java.util.Arrays;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用简短的例子练习声明、表达式、流程控制、字符串、数组和方法。 */
public final class JavaSyntaxBasicsLessons {
    private JavaSyntaxBasicsLessons() {}

    public static void main(String[] args) {
        // 传课名可以单独练习。无参数时依次运行本类的六节课。
        if (args.length == 0) {
            args = new String[]{"variables", "operators", "control-flow", "methods", "arrays", "strings"};
        }
        for (String lesson : args) {
            switch (lesson) {
                case "variables" -> variables();
                case "operators" -> operators();
                case "control-flow" -> controlFlow();
                case "methods" -> methods();
                case "arrays" -> arrays();
                case "strings" -> strings();
                default -> throw new IllegalArgumentException("未知语法课：" + lesson);
            }
        }
    }

    static void variables() {
        System.out.println("--- 变量、类型与赋值 ---");

        // 声明的写法是「类型 变量名 = 初始值」。声明后可以用变量名读写它。
        int score = 60;
        score = 75;
        final int PASS_SCORE = 60; // final 变量赋值一次，后面持续使用这个值。
        boolean passed = score >= PASS_SCORE;
        check("赋值后使用新值", score == 75 && passed, score);

        // bonus 的作用域限于这对花括号，var 根据初始值推断它的类型为 int。
        int adjustedScore;
        {
            var bonus = 5;
            adjustedScore = score + bonus;
        }
        // 外层变量在代码块内得到值，离开代码块后还能继续使用。
        check("局部变量的类型推断与块作用域", adjustedScore == 80, adjustedScore);

        // byte、short、int、long 保存整数，能表示的范围逐级扩大。L 表示 long 字面量。
        byte smallNumber = 12;
        short mediumNumber = 300;
        long largeNumber = 3_000_000_000L; // 下划线用于提高可读性。
        check("整数类型可以表示不同范围的值", smallNumber + mediumNumber == 312
                && largeNumber > Integer.MAX_VALUE, largeNumber);

        // float 和 double 保存浮点数。带小数点的数字默认是 double，F 表示 float 字面量。
        float length = 1.5F;
        double width = 2.5;
        double area = length * width; // 计算时 float 会提升为 double。
        check("浮点数计算面积", area == 3.75, area);

        // char 用单引号保存一个 UTF-16 代码单元，String 用双引号表示文本。
        char grade = 'B';
        String name = "Ada";
        String report = name + " 的等级是 " + grade;
        check("把字符拼进字符串", report.equals("Ada 的等级是 B"), report);
    }

    static void operators() {
        System.out.println("--- 算术、比较、逻辑和位运算 ---");
        int left = 7;
        int right = 2;

        // 乘除的优先级高于加减。用括号明确希望先算哪一部分。
        int first = left + right * 3;
        int second = (left + right) * 3;
        check("括号改变求值顺序", first == 13 && second == 27, first + " / " + second);

        // 两个整数用 / 相除时，商的小数部分会被截去。% 取得余数。
        int quotient = left / right;
        int remainder = left % right;
        double decimal = (double) left / right; // 先把左操作数转换为 double。
        check("整数商、余数与浮点除法",
                quotient == 3 && remainder == 1 && decimal == 3.5, quotient + " / " + remainder + " / " + decimal);

        // == 比较相等。&& 要求两边都成立，|| 表示至少一边成立，! 反转布尔值。
        boolean inRange = left >= 1 && left <= 10;
        boolean isBoundary = left == 1 || left == 10;
        check("组合多个条件", inRange && !isBoundary, inRange + " / " + isBoundary);

        // && 在左侧为 false 时跳过右侧，|| 在左侧为 true 时跳过右侧。
        String optional = null;
        boolean present = optional != null && !optional.isEmpty();
        boolean missing = optional == null || optional.isEmpty();
        check("短路避免调用空引用", !present && missing, missing);

        // 条件表达式按布尔条件选择一个结果，可以直接赋给变量。
        int larger = left > right ? left : right;
        check("三元条件表达式选出较大的值", larger == 7, larger);

        int points = 10;
        points += 2; // 等价于 points = points + 2。
        points++;    // 这里单独使用自增，points 再增加 1。
        check("复合赋值和自增", points == 13, points);

        // 放在表达式里时，后置自增先取旧值，前置自增先更新再取值。
        int counter = 1;
        int oldValue = counter++;
        int newValue = ++counter;
        check("前置与后置自增的取值顺序", oldValue == 1 && newValue == 3, oldValue + " / " + newValue);

        // 按位与、或、异或和取反都作用于整数的二进制位。
        int bits = 0b1010;
        int mask = 0b0011;
        check("按位与得到交集，或得到并集，异或保留不同位",
                (bits & mask) == 0b0010 && (bits | mask) == 0b1011 && (bits ^ mask) == 0b1001 && ~bits == -11,
                Integer.toBinaryString(bits ^ mask));

        // << 左移，>> 右移时补符号位，>>> 右移时补 0。
        check("左移与两种右移", (3 << 1) == 6 && (-4 >> 1) == -2 && (-4 >>> 1) == 2_147_483_646,
                -4 >>> 1);
    }

    static void controlFlow() {
        System.out.println("--- 分支与循环 ---");
        int score = 76;
        String grade;
        // 条件从上到下检查，执行第一个成立的分支。最后的 else 处理剩余情况。
        if (score >= 90) {
            grade = "优秀";
        } else if (score >= 60) {
            grade = "及格";
        } else {
            grade = "待提高";
        }
        check("if / else if / else 按范围分支", grade.equals("及格"), grade);

        // switch 对照固定的值。箭头右边给出分支的结果，default 接住其他值。
        int day = 2;
        String dayName = switch (day) {
            case 1 -> "周一";
            case 2 -> "周二";
            default -> "其他";
        };
        check("switch 根据值选择一个结果", dayName.equals("周二"), dayName);

        // 冒号分支的 switch 语句用 break 退出，避免接着执行下一个分支。
        String dayLabel;
        switch (day) {
            case 1:
                dayLabel = "一";
                break;
            case 2:
                dayLabel = "二";
                break;
            default:
                dayLabel = "其他";
        }
        check("传统 switch 语句选择正确分支", dayLabel.equals("二"), dayLabel);

        // for 依次执行初始化、条件检查、循环体、更新。i 每轮加 1。
        int sum = 0;
        for (int i = 1; i <= 5; i++) {
            sum += i;
        }
        check("for 累加 1 到 5", sum == 15, sum);

        int selectedSum = 0;
        for (int i = 1; i <= 6; i++) {
            if (i == 2) {
                continue; // 跳过这一轮剩余的语句。
            }
            if (i == 5) {
                break; // 提前结束整条循环。
            }
            selectedSum += i;
        }
        check("跳过 2 并在 5 停止，只累加 1、3、4", selectedSum == 8, selectedSum);

        int remaining = 3;
        while (remaining > 0) { // 先检查条件，每轮把剩余次数减 1。
            remaining--;
        }
        int attempts = 0;
        do {
            attempts++;
        } while (remaining > 0); // do-while 先执行循环体，所以这里会执行一次。
        check("while 和 do-while 的检查时机", remaining == 0 && attempts == 1, attempts);
    }

    static void strings() {
        System.out.println("--- 字符串拼接、查找与比较 ---");
        String language = "Java";
        String title = language + " 基础"; // + 把两段文字连起来。
        check("拼接后得到完整标题", title.equals("Java 基础"), title);

        // new 创建独立对象。== 得到 false，equals 比较文本内容会得到 true。
        String sameText = new String(language);
        check("引用不同，字符串内容相同", language != sameText && language.equals(sameText),
                "== " + (language == sameText) + " / equals " + language.equals(sameText));

        // 下标从 0 开始。substring(1, 3) 取下标 1 和 2，截到下标 3 之前。
        char first = language.charAt(0);
        String part = language.substring(1, 3);
        check("读取字符与截取片段", language.length() == 4 && first == 'J' && part.equals("av"), part);

        String answer = "  java  ".trim(); // trim 去掉这个例子首尾的空格。
        check("用 equals 比内容，用 equalsIgnoreCase 忽略大小写",
                !language.equals(answer) && language.equalsIgnoreCase(answer), answer);

        // String 的操作返回结果字符串，原来的文本保持原样。
        String changed = language.replace("Java", "JDK");
        check("replace 的结果需要接收", language.equals("Java") && changed.equals("JDK"), changed);

        // StringBuilder 适合分多次追加文本，最后用 toString 取得普通字符串。
        StringBuilder builder = new StringBuilder(language);
        builder.append(" / ");
        builder.append("基础");
        check("用 StringBuilder 逐段拼接", builder.toString().equals("Java / 基础"), builder.toString());
    }

    static void arrays() {
        System.out.println("--- 数组：创建、下标、遍历、复制与二维数组 ---");
        int[] scores = {70, 80, 90}; // 依次提供初始元素，数组长度为 3。
        int first = scores[0];      // 第一个元素的下标是 0。
        scores[1] = 85;            // 用下标更新第二个元素。
        check("按下标读写，length 返回长度",
                first == 70 && scores[1] == 85 && scores.length == 3, scores.length);

        // 增强 for 每轮拿到一个元素，适合只读取数组元素的场景。
        int total = 0;
        for (int score : scores) {
            total += score;
        }
        check("遍历得到总分", total == 245, total);

        // new int[2] 分配两个元素，它们都从默认值 0 开始。
        int[] counts = new int[2];
        check("新 int 数组的默认值", counts[0] == 0 && counts[1] == 0, counts[0] + " / " + counts[1]);

        // 按下标遍历时可以更新元素。循环条件 i < length 把最后一个下标限制在 length - 1。
        for (int i = 0; i < counts.length; i++) {
            counts[i] = i + 1;
        }
        check("按下标遍历并写入", Arrays.equals(counts, new int[]{1, 2}), Arrays.toString(counts));

        // length 为 2，合法下标只有 0 和 1。把循环条件写成 i <= length 会访问越界。
        try {
            System.out.println(counts[counts.length]);
            throw new IllegalStateException("应该检测到数组越界");
        } catch (ArrayIndexOutOfBoundsException expected) {
            check("下标等于 length 时越界", true, expected.getClass().getSimpleName());
        }

        // 先创建独立副本，再排序副本。Arrays.sort 会直接修改传入的数组。
        int[] original = {3, 1, 2};
        int[] sorted = Arrays.copyOf(original, original.length);
        Arrays.sort(sorted);
        check("复制后排序，原数组保留顺序",
                Arrays.equals(sorted, new int[]{1, 2, 3}) && Arrays.equals(original, new int[]{3, 1, 2}),
                Arrays.toString(sorted));

        // 二维数组的每个元素也是一个数组，每一行可以有不同的长度。
        int[][] rows = {{10, 20}, {30}};
        int rowTotal = 0;
        for (int[] row : rows) {
            for (int value : row) {
                rowTotal += value;
            }
        }
        check("访问二维数组并按行遍历",
                rows[0].length == 2 && rows[1].length == 1 && rows[1][0] == 30 && rowTotal == 60, rowTotal);

        // 可变参数底层就是数组，已有数组时可以直接传进去。
        check("数组可以作为可变参数传给方法", sum(counts) == 3, sum(counts));
    }

    static void methods() {
        System.out.println("--- 定义与调用方法 ---");
        int subtotal = 20;
        int shipping = 5;
        // 调用时传入实参，按参数的顺序传给方法。等方法返回后，把结果存入 total。
        int total = add(subtotal, shipping);
        printTotal(total);
        check("带参数的方法返回计算结果", total == 25 && subtotal == 20, total);

        // 可变参数可以逐个传值。省略这一组参数时，方法收到长度为 0 的数组。
        // 学完数组后也可以试试 sum(new int[]{2, 3, 4})，结果同样为 9。
        check("可变参数可以传多个值或不传值", sum(2, 3, 4) == 9 && sum() == 0, sum(2, 3, 4));
    }

    // add 的返回类型是 int。括号为形参列表，return 把结果交还给调用方。
    private static int add(int left, int right) {
        int sum = left + right; // sum 只在 add 的方法体中可见。
        return sum;
    }

    // int... 参数写在参数列表末尾。方法内部把它当作 int[] 使用。
    private static int sum(int... values) {
        int total = 0;
        for (int value : values) {
            total += value;
        }
        return total;
    }

    private static void printTotal(int total) {
        // void 方法执行输出动作。调用时直接写 printTotal(total)。
        System.out.println("合计：" + total);
    }
}
