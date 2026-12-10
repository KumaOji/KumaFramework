package com.kuma.cloud.lab.javacore.io;

import java.nio.file.Path;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 比较路径的拼接、规范化、相对化和按组件比较。 */
public final class PathOperationsLesson {
    private PathOperationsLesson() {}

    public static void main(String[] args) {
        Path base = Path.of("").toAbsolutePath().normalize();
        Path courses = base.resolve("courses");
        Path planned = courses.resolve(Path.of("draft", "..", "java", "notes.md"));
        Path notes = planned.normalize();
        Path relative = courses.relativize(notes);
        check("规范化消去 draft/..，相对化得到 java/notes.md",
                !planned.equals(notes) && relative.equals(Path.of("java", "notes.md"))
                        && courses.resolve(relative).equals(notes), relative);

        Path archive = base.resolve("courses-archive").resolve("notes.md");
        check("字符前缀相同的同级目录不共享 courses 路径组件",
                archive.toString().startsWith(courses.toString()) && !archive.startsWith(courses),
                courses.relativize(archive));

        // Path.resolve 并不总会拼接。右侧是绝对路径时，直接返回右侧。
        check("resolve 遇到绝对路径直接采用该路径",
                archive.isAbsolute() && courses.resolve(archive).equals(archive), archive.getParent().getFileName());
    }
}
