package com.kuma.cloud.lab.javacore.number;

import java.math.BigInteger;
import java.util.HexFormat;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照大整数的无符号字节导入、进位及精确窄化。 */
public final class BigIntegerLesson {
    private BigIntegerLesson() {}

    public static void main(String[] args) {
        byte[] idBytes = HexFormat.of().parseHex("ffffffffffffffff");
        // 单参数构造器按有符号补码解释字节。显式传入正号则把同一串字节视为无符号数值。
        var signed = new BigInteger(idBytes);
        var unsigned = new BigInteger(1, idBytes);
        check("相同的八字节按补码读为 -1，按无符号读为 2^64 - 1",
                signed.equals(BigInteger.valueOf(-1))
                        && unsigned.equals(new BigInteger("18446744073709551615")) && unsigned.bitLength() == 64,
                List.of(signed, unsigned, unsigned.bitLength()));

        var next = unsigned.add(BigInteger.ONE);
        check("加一产生第 65 位，原编号保持不变",
                next.equals(BigInteger.ONE.shiftLeft(64)) && next.bitLength() == 65
                        && unsigned.toString(16).equals("ffffffffffffffff"),
                List.of(next, next.bitLength(), unsigned));

        long truncated = unsigned.longValue();
        try {
            unsigned.longValueExact();
            throw new IllegalStateException("无符号最大值超出了 long 的正数范围");
        } catch (ArithmeticException expected) {
            check("longValue 只保留低位，longValueExact 报告越界",
                    truncated == -1 && signed.longValueExact() == -1, truncated);
        }
        byte[] largestSigned = HexFormat.of().parseHex("7fffffffffffffff");
        long exact = new BigInteger(largestSigned).longValueExact();
        check("最高位为零时，有符号和无符号解释都得到 Long.MAX_VALUE",
                exact == Long.MAX_VALUE && new BigInteger(1, largestSigned).longValueExact() == exact, exact);

        // toByteArray 会保存符号。对于最高位为 1 的正数，它在八个数据字节前补一个 0。
        byte[] encoded = unsigned.toByteArray();
        check("输出补码需额外符号字节，重新读取后恢复正数",
                encoded.length == 9 && encoded[0] == 0 && new BigInteger(encoded).equals(unsigned),
                HexFormat.of().formatHex(encoded));
    }
}
