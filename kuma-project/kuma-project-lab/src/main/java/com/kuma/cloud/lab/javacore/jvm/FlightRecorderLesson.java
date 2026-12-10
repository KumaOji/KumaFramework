package com.kuma.cloud.lab.javacore.jvm;

import jdk.jfr.Event;
import jdk.jfr.Label;
import jdk.jfr.Name;
import jdk.jfr.Recording;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordingFile;

import java.nio.file.Files;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 录制自定义 JFR 事件，再从临时 .jfr 文件读回字段。 */
public final class FlightRecorderLesson {
    private static final String EVENT_NAME = "com.kuma.lab.LessonIndexed";

    private FlightRecorderLesson() {}

    public static void main(String[] args) throws Exception {
        var output = Files.createTempFile("kuma-lesson-index", ".jfr");
        try {
            try (var recording = new Recording()) {
                recording.enable(LessonIndexed.class).withoutThreshold().withoutStackTrace();
                recording.start();

                var committed = new LessonIndexed();
                committed.begin();
                committed.subject = "Java";
                committed.entries = 3;
                committed.end();
                committed.commit();

                var discarded = new LessonIndexed();
                discarded.begin();
                discarded.subject = "Draft";
                discarded.entries = 99;
                // begin/end 只标记时间，缺少 commit 的草稿不会进入录制。
                discarded.end();

                recording.stop();
                recording.dump(output);
            }

            var events = RecordingFile.readAllEvents(output).stream()
                    .filter(event -> event.getEventType().getName().equals(EVENT_NAME))
                    .toList();
            check("录制中只找到一条已提交的课程事件", events.size() == 1, events.size());
            RecordedEvent indexed = events.getFirst();
            String subject = indexed.getString("subject");
            int entries = indexed.getInt("entries");
            check("读回课程名和索引条数",
                    subject.equals("Java") && entries == 3 && !indexed.getDuration().isNegative(),
                    subject + " / " + entries);
        } finally {
            Files.deleteIfExists(output);
        }
    }

    @Name(EVENT_NAME)
    @Label("Lesson indexed")
    static final class LessonIndexed extends Event {
        @Label("Subject")
        String subject;

        @Label("Indexed entries")
        int entries;
    }
}
