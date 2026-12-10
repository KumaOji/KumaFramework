package com.kuma.cloud.lab.javacore.io;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.ReadOnlyBufferException;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 用两个 int 的缓冲区练习写入、翻转、保留未读数据和字节序。 */
public final class ByteBufferLesson {
    private ByteBufferLesson() {}

    public static void main(String[] args) {
        // 8 字节能装两个 int。写入后 position 指向下一个写入位置。
        ByteBuffer buffer = ByteBuffer.allocate(8);
        buffer.putInt(21).putInt(42);
        check("已写满缓冲区", buffer.position() == 8 && buffer.remaining() == 0,
                List.of(buffer.position(), buffer.limit(), buffer.capacity()));

        try {
            buffer.getInt();
            throw new IllegalStateException("写满后的位置没有字节可读");
        } catch (BufferUnderflowException expected) {
            check("直接在写入位置读取会抛异常", true, expected.getClass().getSimpleName());
        }
        // flip 将 limit 设为旧 position，并从开头读取。读一个 int 后还有四个未读字节。
        buffer.flip();
        int first = buffer.getInt();
        check("切到读取状态，读到第一个值 21，剩 4 字节",
                first == 21 && buffer.remaining() == 4, List.of(first, buffer.remaining()));

        // compact 把未读字节移到开头并准备追加。若此处改用 clear，下次写入可能覆盖未读值。
        buffer.compact();
        buffer.putInt(63);
        buffer.flip();
        List<Integer> values = List.of(buffer.getInt(), buffer.getInt());
        check("保留未读的 42，再接上新写入的 63", values.equals(List.of(42, 63)) && !buffer.hasRemaining(), values);

        // 相同的四个字节换一种顺序解释，数字就变了。读二进制格式时要使用约定的字节序。
        byte[] bytes = {1, 2, 3, 4};
        int bigEndian = ByteBuffer.wrap(bytes).order(ByteOrder.BIG_ENDIAN).getInt();
        int littleEndian = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).getInt();
        check("按大端读到 0x01020304，按小端读到 0x04030201",
                bigEndian == 0x01020304 && littleEndian == 0x04030201,
                Integer.toHexString(bigEndian) + " / " + Integer.toHexString(littleEndian));

        // slice 从当前位置划出视图。视图的读写位置独立，但底层字节与原缓冲区共享。
        ByteBuffer original = ByteBuffer.wrap(new byte[]{10, 20, 30});
        original.position(1);
        ByteBuffer slice = original.slice();
        byte observed = slice.get();
        slice.put(0, (byte) 99);
        check("切片移动自己的位置，写入同时修改原缓冲区",
                observed == 20 && original.position() == 1 && slice.position() == 1 && original.get(1) == 99,
                List.of(observed, original.get(1)));

        // 只读视图会拒绝写入，通过原缓冲区写入的变化仍会在视图中看到。
        ByteBuffer readOnly = slice.asReadOnlyBuffer();
        original.put(1, (byte) 42);
        try {
            readOnly.put(0, (byte) 0);
            throw new IllegalStateException("只读缓冲区应该拒绝写入");
        } catch (ReadOnlyBufferException expected) {
            check("只读视图拒绝写入，但仍反映原缓冲区的变化", readOnly.get(0) == 42, readOnly.get(0));
        }
    }
}
