package com.kuma.cloud.lab.javacore.io;

import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 验证 UTF-8 字符跨读取边界时需要保留的字节，以及 EOF 的区别。 */
public final class Utf8ChunkDecoderLesson {
    private Utf8ChunkDecoderLesson() {}

    public static void main(String[] args) {
        String text = "A汉B";
        byte[] encoded = text.getBytes(StandardCharsets.UTF_8);
        int split = 3; // ASCII 字母和汉字的前两个字节。
        var bytes = ByteBuffer.allocate(encoded.length);
        var output = CharBuffer.allocate(text.length());
        var decoder = StandardCharsets.UTF_8.newDecoder().onMalformedInput(CodingErrorAction.REPORT);

        bytes.put(encoded, 0, split).flip();
        var partial = decoder.decode(bytes, output, false);
        check("第一块只输出 A，未完成的汉字仍有两个字节留在输入缓冲区",
                partial.isUnderflow() && output.position() == 1 && output.get(0) == 'A' && bytes.remaining() == 2,
                List.of(partial, bytes.remaining()));

        // compact 保留解码器还没消耗的两个字节，下一块紧接在它们后面。
        bytes.compact();
        bytes.put(encoded, split, encoded.length - split).flip();
        var complete = decoder.decode(bytes, output, true);
        check("最后一块拼回完整字符，输入缓冲已经耗尽",
                complete.isUnderflow() && !bytes.hasRemaining(), complete);
        var flushed = decoder.flush(output);
        String decoded = output.flip().toString();
        check("完成解码和 flush 后可读出完整文本", flushed.isUnderflow() && text.equals(decoded), decoded);

        var truncated = ByteBuffer.wrap(encoded, 0, split);
        decoder.reset();
        var incompleteAtEof = decoder.decode(truncated, CharBuffer.allocate(text.length()), true);
        check("如果第一块就是 EOF，未完成的两个字节会成为格式错误",
                incompleteAtEof.isMalformed() && incompleteAtEof.length() == 2, incompleteAtEof);
    }
}
