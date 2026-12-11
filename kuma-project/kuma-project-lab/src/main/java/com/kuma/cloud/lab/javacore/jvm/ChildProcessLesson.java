package com.kuma.cloud.lab.javacore.jvm;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static com.kuma.cloud.lab.support.LabExperimentSupport.get;

/** 用当前 JDK 启动独立子进程，观察 PID、退出通知和退出码。 */
public final class ChildProcessLesson {
    private ChildProcessLesson() {}

    public static void main(String[] args) throws Exception {
        Path bin = Path.of(System.getProperty("java.home"), "bin");
        Path java = Files.isExecutable(bin.resolve("java")) ? bin.resolve("java") : bin.resolve("java.exe");
        Path classes = Path.of(Child.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        // 只传入这个类所在的目录或 JAR，子进程无需加载实验模块的其他依赖。
        Process child = new ProcessBuilder(java.toString(), "-cp", classes.toString(), Child.class.getName(),
                "--title=Java 25", "notes spring.md", "")
                .redirectError(ProcessBuilder.Redirect.INHERIT)
                .start();
        try (var input = child.getOutputStream(); var output = child.getInputStream()) {
            ProcessHandle handle = child.toHandle();
            var exit = handle.onExit();
            check("父进程发出信号前，子进程仍然存活，退出通知未完成",
                    handle.isAlive() && child.pid() == handle.pid() && !exit.isDone(), handle.pid());

            input.write(1);
            input.flush();
            var exited = get(exit);
            // ProcessHandle 通知退出后，Process 仍负责提供退出码和进程流。
            if (!child.waitFor(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("等待子进程状态超时");
            }
            var lines = new String(output.readAllBytes(), StandardCharsets.UTF_8).lines().toList();
            check("退出通知对应同一个 PID，退出码和子进程的标准输出也可读取",
                    exited.pid() == handle.pid() && !child.isAlive() && child.exitValue() == 7
                            && lines.size() == 2 && lines.getFirst().equals("child=" + handle.pid()),
                    List.of(lines, child.exitValue()));
            check("包含空格的参数和空参数仍各占一个位置",
                    lines.get(1).equals("args=[--title=Java 25, notes spring.md, ]"), lines.get(1));
        } finally {
            if (child.isAlive()) {
                child.destroyForcibly();
                child.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }

    public static final class Child {
        private Child() {}

        public static void main(String[] args) throws Exception {
            int token = System.in.read();
            System.out.println("child=" + ProcessHandle.current().pid());
            System.out.println("args=" + Arrays.toString(args));
            System.exit(token == 1 ? 7 : 3);
        }
    }
}
