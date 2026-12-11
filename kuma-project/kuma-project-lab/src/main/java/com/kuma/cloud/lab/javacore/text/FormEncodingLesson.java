package com.kuma.cloud.lab.javacore.text;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.charset.StandardCharsets.UTF_8;

/** 对照表单字段值和 URI 路径中空格、加号与非 ASCII 字符的表示。 */
public final class FormEncodingLesson {
    private FormEncodingLesson() {}

    public static void main(String[] args) throws URISyntaxException {
        String title = "C++ 入门";
        String encoded = URLEncoder.encode(title, UTF_8);
        check("表单编码用加号表示空格，用 %2B 表示字面加号",
                encoded.equals("C%2B%2B+%E5%85%A5%E9%97%A8") && URLDecoder.decode(encoded, UTF_8).equals(title),
                encoded);

        var uri = new URI("https", "example.test", "/courses/" + title, null, null);
        var ascii = URI.create(uri.toASCIIString());
        String path = ascii.getPath();
        check("URI 路径用 %20 表示空格，解码路径时保留字面加号",
                ascii.getRawPath().equals("/courses/C++%20%E5%85%A5%E9%97%A8") && path.equals("/courses/" + title),
                List.of(ascii.getRawPath(), path));

        // URLDecoder 适用表单数据。如果用于整条路径，字面加号会被当成表单中的空格。
        String decodedAsForm = URLDecoder.decode(ascii.getRawPath(), UTF_8);
        check("对 URI 路径误用表单解码会改变课程名",
                decodedAsForm.equals("/courses/C   入门") && !decodedAsForm.equals(path), decodedAsForm);
    }
}
