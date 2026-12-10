package com.kuma.cloud.lab.javacore.io;

import com.kuma.cloud.lab.javacore.io.domain.vo.FileEntryVO;
import com.kuma.cloud.lab.javacore.io.domain.vo.FileOperationResultVO;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Java 文件 I/O 与 NIO 演示。
 */
public final class FileLabSupport {

    private final Path workspace;

    public FileLabSupport(String workspacePath) {
        // 把配置值转成规范化绝对路径，后续统一以此解析实验文件名。
        this.workspace = Path.of(workspacePath).toAbsolutePath().normalize();
    }

    public Path workspace() {
        return workspace;
    }

    public FileOperationResultVO writeText(String relativePath, String content, boolean append) throws IOException {
        Path target = resolve(relativePath);
        Files.createDirectories(target.getParent());
        if (append) {
            // CREATE 在文件缺失时创建，APPEND 从文件末尾继续写。
            Files.writeString(
                    target,
                    content,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } else {
            // TRUNCATE_EXISTING 先把已有文件截短，再写入完整的新内容。
            Files.writeString(
                    target,
                    content,
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        }
        return result("WRITE_TEXT", target, "使用 Files.writeString 写入 UTF-8 文本");
    }

    public FileOperationResultVO readText(String relativePath) throws IOException {
        Path target = resolve(relativePath);
        // 使用与写入相同的 UTF-8 解码。Files.size 返回字节数。
        String content = Files.readString(target, StandardCharsets.UTF_8);
        return new FileOperationResultVO(
                "READ_TEXT",
                target.toString(),
                Files.size(target),
                content,
                "使用 Files.readString 读取");
    }

    public FileOperationResultVO copy(String sourceRelativePath, String targetRelativePath) throws IOException {
        Path source = resolve(sourceRelativePath);
        Path target = resolve(targetRelativePath);
        Files.createDirectories(target.getParent());
        // 同一个实验可重复运行，重复复制时替换目标文件。
        Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        return result("COPY", target, "自 " + source.getFileName() + " 复制");
    }

    public List<FileEntryVO> list(String relativeDir) throws IOException {
        Path dir = resolve(relativeDir);
        Files.createDirectories(dir);
        List<FileEntryVO> entries = new ArrayList<>();
        // Files.list 只列出当前目录的直接子项。关闭 Stream 时会释放目录资源。
        try (Stream<Path> paths = Files.list(dir)) {
            paths.sorted().forEach(path -> {
                try {
                    entries.add(new FileEntryVO(
                            workspace.relativize(path).toString().replace('\\', '/'),
                            Files.isDirectory(path),
                            Files.isDirectory(path) ? -1L : Files.size(path)));
                } catch (IOException ex) {
                    // 单个条目无法读取时用 -1 标记，继续列出其余条目。
                    entries.add(new FileEntryVO(path.toString(), false, -1L));
                }
            });
        }
        return entries;
    }

    public List<String> ioNotes() {
        return List.of(
                "java.io：面向流的经典 API，如 FileInputStream / BufferedReader",
                "java.nio.file（NIO.2）：Path + Files 工具类，支持 walk、copy、watch 等",
                "字符集应显式指定 StandardCharsets.UTF_8，避免平台默认编码差异",
                "大文件优先使用流式读写或 FileChannel，避免一次性 readAllBytes");
    }

    private FileOperationResultVO result(String operation, Path target, String note) throws IOException {
        return new FileOperationResultVO(
                operation,
                target.toString(),
                Files.exists(target) ? Files.size(target) : 0L,
                null,
                note);
    }

    private Path resolve(String relativePath) {
        // normalize 化简路径中的 . 和 ..，startsWith 按路径组件检查工作目录前缀。
        Path resolved = workspace.resolve(relativePath).normalize();
        if (!resolved.startsWith(workspace)) {
            throw new IllegalArgumentException("路径越界，仅允许访问工作目录内文件: " + relativePath);
        }
        return resolved;
    }

}
