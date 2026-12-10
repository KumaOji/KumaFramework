package com.kuma.cloud.lab.javacore.io;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static java.nio.file.FileVisitResult.CONTINUE;
import static java.nio.file.FileVisitResult.SKIP_SUBTREE;

/** 观察文件树的进入、文件访问和退出回调，以及跳过子树的行为。 */
public final class FileTreeVisitorLesson {
    private FileTreeVisitorLesson() {}

    public static void main(String[] args) throws IOException {
        Path root = Files.createTempDirectory("kuma-visit-");
        Path published = root.resolve("published");
        Path drafts = root.resolve("drafts");
        Path chapter = published.resolve("chapter.md");
        Path draft = drafts.resolve("draft.md");
        try {
            Files.createDirectory(published);
            Files.createDirectory(drafts);
            Files.writeString(chapter, "课程正文");
            Files.writeString(draft, "课程草稿");

            List<Visit> visits = new ArrayList<>();
            Files.walkFileTree(root, new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
                    visits.add(new Visit("enter", root.relativize(directory)));
                    return directory.equals(drafts) ? SKIP_SUBTREE : CONTINUE;
                }

                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                    visits.add(new Visit("file", root.relativize(file)));
                    return CONTINUE;
                }

                @Override
                public FileVisitResult postVisitDirectory(Path directory, IOException failure) throws IOException {
                    if (failure != null) {
                        throw failure;
                    }
                    visits.add(new Visit("leave", root.relativize(directory)));
                    return CONTINUE;
                }
            });

            int entered = visits.indexOf(new Visit("enter", root.relativize(published)));
            int file = visits.indexOf(new Visit("file", root.relativize(chapter)));
            int left = visits.indexOf(new Visit("leave", root.relativize(published)));
            check("同一目录的文件回调发生在进入与退出之间", entered >= 0 && entered < file && file < left, visits);

            Path relativeDrafts = root.relativize(drafts);
            check("发现草稿目录后跳过整个子树，目录内的文件不进入结果",
                    visits.contains(new Visit("enter", relativeDrafts))
                            && visits.stream().filter(visit -> visit.path().startsWith(relativeDrafts)).count() == 1
                            && Files.isRegularFile(draft), relativeDrafts);
        } finally {
            Files.deleteIfExists(chapter);
            Files.deleteIfExists(draft);
            Files.deleteIfExists(published);
            Files.deleteIfExists(drafts);
            Files.deleteIfExists(root);
        }
    }

    record Visit(String phase, Path path) {}
}
