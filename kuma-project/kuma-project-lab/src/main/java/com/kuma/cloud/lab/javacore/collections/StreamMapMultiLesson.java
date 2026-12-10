package com.kuma.cloud.lab.javacore.collections;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照 mapMulti 和 flatMap 如何把每个输入映射为零个或多个结果。 */
public final class StreamMapMultiLesson {
    private StreamMapMultiLesson() {}

    public static void main(String[] args) {
        List<Module> modules = List.of(
                new Module("Java", true, List.of(15, 25)),
                new Module("草稿", false, List.of(90)),
                new Module("待排课", true, List.of()),
                new Module("Spring", true, List.of(30)));

        var planned = modules.stream().<Slot>mapMulti((module, emit) -> {
            if (module.published()) {
                for (int minutes : module.minutes()) {
                    emit.accept(new Slot(module.title(), minutes));
                }
            }
        }).toList();
        var baseline = modules.stream().filter(Module::published)
                .flatMap(module -> module.minutes().stream().map(minutes -> new Slot(module.title(), minutes)))
                .toList();
        check("每个模块可以输出零节或多节课，结果与 filter 加 flatMap 一致",
                planned.equals(List.of(new Slot("Java", 15), new Slot("Java", 25), new Slot("Spring", 30)))
                        && planned.equals(baseline), planned);

        int total = modules.stream().filter(Module::published)
                .mapMultiToInt((module, emit) -> module.minutes().forEach(emit::accept))
                .sum();
        check("mapMultiToInt 将时长交给 IntStream 求和", total == 70, total);
    }

    record Module(String title, boolean published, List<Integer> minutes) {}

    record Slot(String module, int minutes) {}
}
