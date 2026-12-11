package com.kuma.cloud.lab.spring.http;

import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.MediaType;
import org.springframework.http.converter.ResourceHttpMessageConverter;
import org.springframework.mock.http.MockHttpOutputMessage;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 对照一次性流资源和可重复读取的字节数组资源。 */
public final class SpringResourceStreamLesson {
    private SpringResourceStreamLesson() {}

    public static void main(String[] args) throws IOException {
        byte[] bytes = "课程".getBytes(UTF_8);

        var lengthProbe = new InputStreamResource(new ByteArrayInputStream(bytes));
        long measured = lengthProbe.contentLength();
        try {
            lengthProbe.getInputStream();
            throw new AssertionError("一次性资源读取长度后不应再次打开");
        } catch (IllegalStateException expected) {
            check("直接求一次性资源的长度会消费流", measured == bytes.length && lengthProbe.isOpen(), measured);
        }

        var opens = new AtomicInteger();
        var oneShot = new InputStreamResource(() -> {
            opens.incrementAndGet();
            return new ByteArrayInputStream(bytes);
        });
        check("延迟提供 InputStream 时，构造资源不会打开流", opens.get() == 0, opens.get());

        var converter = new ResourceHttpMessageConverter();
        var streamed = new MockHttpOutputMessage();
        converter.write(oneShot, MediaType.APPLICATION_OCTET_STREAM, streamed);
        long streamedLength = streamed.getHeaders().getContentLength();
        check("HTTP 转换器跳过一次性资源的长度探测，只打开一次并写出完整正文",
                opens.get() == 1 && streamedLength == -1 && Arrays.equals(streamed.getBodyAsBytes(), bytes),
                List.of(opens.get(), streamedLength, streamed.getBodyAsBytes().length));

        var repeatable = new ByteArrayResource(bytes);
        var first = new MockHttpOutputMessage();
        var second = new MockHttpOutputMessage();
        converter.write(repeatable, MediaType.APPLICATION_OCTET_STREAM, first);
        converter.write(repeatable, MediaType.APPLICATION_OCTET_STREAM, second);
        check("字节数组资源可重复写出，并提供准确的 Content-Length",
                first.getHeaders().getContentLength() == bytes.length
                        && second.getHeaders().getContentLength() == bytes.length
                        && Arrays.equals(first.getBodyAsBytes(), bytes) && Arrays.equals(second.getBodyAsBytes(), bytes),
                List.of(first.getHeaders().getContentLength(), second.getHeaders().getContentLength()));
    }
}
