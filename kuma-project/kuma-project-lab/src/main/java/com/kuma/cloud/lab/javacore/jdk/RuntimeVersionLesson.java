package com.kuma.cloud.lab.javacore.jdk;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 解析并比较 JDK 版本号、预发行标记、构建号和可选标识。 */
public final class RuntimeVersionLesson {
    private RuntimeVersionLesson() {}

    public static void main(String[] args) {
        var lts = Runtime.Version.parse("25.0.2+9-LTS");
        check("可以分别读取版本号、构建号和可选标识",
                lts.version().equals(List.of(25, 0, 2)) && lts.feature() == 25 && lts.update() == 2
                        && lts.build().orElseThrow() == 9 && lts.optional().orElseThrow().equals("LTS"), lts);

        var patchTen = Runtime.Version.parse("25.0.10");
        var patchTwo = Runtime.Version.parse("25.0.2");
        check("更新号按数字比较，所以 25.0.10 晚于 25.0.2", patchTen.compareTo(patchTwo) > 0,
                List.of(patchTwo, patchTen));

        var preview = Runtime.Version.parse("25-ea+10");
        var release = Runtime.Version.parse("25+1");
        check("版本数字相同时，预发行版排在正式版之前",
                preview.pre().orElseThrow().equals("ea") && preview.compareTo(release) < 0,
                List.of(preview, release));

        var sameBuild = Runtime.Version.parse("25.0.2+9");
        check("忽略可选标识时，带 LTS 标识和不带标识的同一构建比较相等",
                lts.compareToIgnoreOptional(sameBuild) == 0 && lts.compareTo(sameBuild) != 0,
                List.of(lts, sameBuild));
    }
}
