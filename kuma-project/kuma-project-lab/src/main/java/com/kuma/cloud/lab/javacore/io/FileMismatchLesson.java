package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 用临时文件对照文件身份、内容相等和首个差异偏移。 */
public final class FileMismatchLesson {
    private FileMismatchLesson() {}

    public static void main(String[] args) throws IOException {
        Path directory = Files.createTempDirectory("kuma-file-mismatch-");
        Path published = directory.resolve("catalog.txt");
        Path incoming = directory.resolve("incoming.txt");
        try {
            String text = "Java课A";
            Files.writeString(published, text, UTF_8);
            Files.copy(published, incoming);

            long identical = Files.mismatch(published, incoming);
            check("不同文件可以有相同字节，mismatch 此时返回 -1",
                    identical == -1 && !Files.isSameFile(published, incoming)
                            && Files.isSameFile(published, published), identical);

            // A 前面的汉字占 3 个 UTF-8 字节，因此差异位置用字节计数是 7。
            Files.writeString(incoming, "Java课B", UTF_8);
            long changed = Files.mismatch(published, incoming);
            check("等长文件首个不同字节位于偏移 7", changed == 7, changed);

            Files.writeString(incoming, text + "\nSpring", UTF_8);
            long forward = Files.mismatch(published, incoming);
            long backward = Files.mismatch(incoming, published);
            long shortLength = Files.size(published);
            check("前缀完全相同时，差异偏移等于较短文件长度，交换参数结果一致",
                    shortLength == 8 && forward == shortLength && backward == shortLength,
                    List.of(forward, backward, shortLength));
        } finally {
            Files.deleteIfExists(incoming);
            Files.deleteIfExists(published);
            Files.deleteIfExists(directory);
        }
    }
}
