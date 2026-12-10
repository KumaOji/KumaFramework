package com.kuma.cloud.lab.javacore.io;

import java.io.EOFException;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;
import static java.nio.file.StandardOpenOption.READ;
import static java.nio.file.StandardOpenOption.TRUNCATE_EXISTING;
import static java.nio.file.StandardOpenOption.WRITE;

/** 用文件通道读写带长度头的 UTF-8 记录。 */
public final class FileChannelLesson {
    private static final int MAX_PAYLOAD_BYTES = 1024;

    private FileChannelLesson() {}

    public static void main(String[] args) throws IOException {
        Path file = Files.createTempFile("kuma-channel-lesson-", ".bin");
        try {
            String text = "复习 Java";
            byte[] bytes = text.getBytes(UTF_8);
            var header = ByteBuffer.allocate(Integer.BYTES);
            // 长度头存放 UTF-8 字节数。在 write 前 flip，才能让通道看到写好的四个字节。
            header.putInt(bytes.length).flip();
            var body = ByteBuffer.wrap(bytes);
            try (var channel = FileChannel.open(file, WRITE, TRUNCATE_EXISTING)) {
                // Gathering write 按顺序读多个缓冲区。一直写到两个缓冲区均没有剩余数据。
                ByteBuffer[] buffers = {header, body};
                while (header.hasRemaining() || body.hasRemaining()) {
                    if (channel.write(buffers) == 0) {
                        throw new IOException("文件写入没有取得进展");
                    }
                }
            }
            check("记录可读回，文件大小为四字节头加 UTF-8 正文",
                    text.equals(readRecord(file)) && Files.size(file) == bytes.length + Integer.BYTES,
                    Files.size(file));

            // 制造一个缺少最后一字节的记录。即使头部合法，也要验证通道是否真的读取了完整正文。
            try (var channel = FileChannel.open(file, WRITE)) {
                channel.truncate(channel.size() - 1);
            }
            try {
                readRecord(file);
                throw new IllegalStateException("正文被截断时应该读到提前 EOF");
            } catch (EOFException expected) {
                check("截断记录无法被误读为完整文本", true, expected.getMessage());
            }
        } finally {
            Files.deleteIfExists(file);
        }
    }

    private static String readRecord(Path file) throws IOException {
        try (var channel = FileChannel.open(file, READ)) {
            var header = ByteBuffer.allocate(Integer.BYTES);
            readFully(channel, header);
            int size = header.flip().getInt();
            if (size < 0 || size > MAX_PAYLOAD_BYTES) {
                throw new IOException("记录长度超出实验范围 " + size);
            }
            var body = ByteBuffer.allocate(size);
            readFully(channel, body);
            return UTF_8.newDecoder().decode(body.flip()).toString();
        }
    }

    private static void readFully(FileChannel channel, ByteBuffer buffer) throws IOException {
        // read 可能只填充缓冲区的一部分。返回 -1 时还有剩余空间，说明记录比头部承诺的短。
        while (buffer.hasRemaining()) {
            int read = channel.read(buffer);
            if (read < 0) {
                throw new EOFException("记录仍缺 " + buffer.remaining() + " 字节");
            }
            if (read == 0) {
                throw new IOException("文件读取没有取得进展");
            }
        }
    }
}
