package com.kuma.cloud.lab.javacore.io;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.util.Arrays;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证换行符、空行和 EOF 跨读取缓冲区时的行为。 */
public final class BufferedLineBoundaryLesson {
    private BufferedLineBoundaryLesson() {}

    public static void main(String[] args) throws IOException {
        // 缓冲区只有一个字符，所以 CRLF 的两个字符必然由两次底层读取提供。
        try (var reader = new BufferedReader(new StringReader("Java\r\n\r\nSpring\rJDBC\n末行"), 1)) {
            String first = reader.readLine();
            String blank = reader.readLine();
            String second = reader.readLine();
            String third = reader.readLine();
            String last = reader.readLine();
            check("跨缓冲区的 CRLF 仍是一处分隔，空白行和末尾无换行的内容会保留",
                    "Java".equals(first) && "".equals(blank) && "Spring".equals(second)
                            && "JDBC".equals(third) && "末行".equals(last),
                    Arrays.asList(first, blank, second, third, last));
            check("读过最后一行后才返回 null", reader.readLine() == null, "EOF");
        }

        try (var reader = new BufferedReader(new StringReader("Java\r\n"), 1)) {
            String line = reader.readLine();
            check("最后一行带结束符时，不会再产生额外空行",
                    "Java".equals(line) && reader.readLine() == null, line);
        }
    }
}
