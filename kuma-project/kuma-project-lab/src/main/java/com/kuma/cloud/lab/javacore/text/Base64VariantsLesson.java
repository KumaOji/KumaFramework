package com.kuma.cloud.lab.javacore.text;

import java.util.Arrays;
import java.util.Base64;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照基础、URL 和 MIME Base64 的字母表、填充和换行。 */
public final class Base64VariantsLesson {
    private Base64VariantsLesson() {}

    public static void main(String[] args) {
        byte[] input = {(byte) 0xfb, (byte) 0xff};
        String basic = Base64.getEncoder().encodeToString(input);
        String url = Base64.getUrlEncoder().withoutPadding().encodeToString(input);
        check("基础格式保留 +、/ 和填充，URL 格式使用 -、_ 并可省略填充",
                "+/8=".equals(basic) && "-_8".equals(url)
                        && Arrays.equals(input, Base64.getDecoder().decode(basic))
                        && Arrays.equals(input, Base64.getUrlDecoder().decode(url)),
                basic + " / " + url);
        check("基础解码器拒绝 URL 专用字母", rejectsBasic(url), url);

        byte[] attachment = new byte[60];
        Arrays.fill(attachment, (byte) 'x');
        String mime = Base64.getMimeEncoder().encodeToString(attachment);
        String[] lines = mime.split("\r\n", -1);
        check("MIME 编码按 76 个字符折行，MIME 解码恢复原始字节",
                lines.length == 2 && lines[0].length() == 76 && lines[1].length() == 4
                        && Arrays.equals(attachment, Base64.getMimeDecoder().decode(mime))
                        && rejectsBasic(mime), mime.length());
    }

    private static boolean rejectsBasic(String value) {
        try {
            Base64.getDecoder().decode(value);
            return false;
        } catch (IllegalArgumentException expected) {
            return true;
        }
    }
}
