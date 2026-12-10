package com.kuma.cloud.lab.spring.validation;

import org.springframework.beans.InvalidPropertyException;
import org.springframework.beans.MutablePropertyValues;
import org.springframework.validation.DataBinder;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 观察 DataBinder 给列表补齐缺失元素时如何应用自动扩展上限。 */
public final class SpringDataBinderGrowthLesson {
    private SpringDataBinderGrowthLesson() {}

    public static void main(String[] args) {
        var draft = new Schedule();
        var growable = binder(draft, 2);
        bindTitle(growable, 1, "Spring");
        check("上限为 2 时，可自动补齐列表并写入索引 1 的条目",
                draft.getLessons().size() == 2 && "Spring".equals(draft.getLessons().get(1).getTitle())
                        && !growable.getBindingResult().hasErrors(), draft.getLessons().size());

        var limitedDraft = new Schedule();
        var limited = binder(limitedDraft, 2);
        boolean rejected = false;
        try {
            bindTitle(limited, 2, "超出上限");
        } catch (InvalidPropertyException expected) {
            rejected = true;
        }
        check("上限为 2 时，写入索引 2 不会扩展空列表",
                rejected && limitedDraft.getLessons().isEmpty(), limitedDraft.getLessons().size());

        var existing = binder(draft, 1);
        bindTitle(existing, 1, "Spring MVC");
        check("降低上限后仍可编辑已存在的索引，上限只约束扩展",
                draft.getLessons().size() == 2 && "Spring MVC".equals(draft.getLessons().get(1).getTitle())
                        && !existing.getBindingResult().hasErrors(), draft.getLessons().get(1).getTitle());
    }

    private static DataBinder binder(Schedule target, int limit) {
        var binder = new DataBinder(target, "schedule");
        binder.setAllowedFields("lessons[*].title");
        binder.setAutoGrowCollectionLimit(limit);
        return binder;
    }

    private static void bindTitle(DataBinder binder, int index, String title) {
        binder.bind(new MutablePropertyValues(Map.of("lessons[" + index + "].title", title)));
    }

    public static final class Schedule {
        private final List<Lesson> lessons = new ArrayList<>();

        public List<Lesson> getLessons() {
            return lessons;
        }
    }

    public static final class Lesson {
        private String title;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }
    }
}
