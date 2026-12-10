package com.kuma.cloud.lab.spring.mvc;

import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.MissingMatrixVariableException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.MatrixVariable;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.pattern.PathPatternParser;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 用不同的路径段区分同名矩阵变量，并同时读取查询参数。 */
public final class SpringMatrixVariableLesson {
    private static final String ROOT = "/lesson/catalog";

    private SpringMatrixVariableLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new CatalogController())
                .setPatternParser(new PathPatternParser()).build();
        var mapper = JsonMapper.builder().build();

        var result = mvc.perform(get(ROOT + "/java;version=25/sections/io;version=2;tag=nio,stream;tag=file")
                .queryParam("version", "99")).andReturn().getResponse();
        var selection = mapper.readValue(result.getContentAsByteArray(), Selection.class);
        check("按路径段解析同名版本字段，查询参数和重复标签也能单独读取",
                result.getStatus() == 200
                        && new Selection("java", "io", 25, 2, 99, List.of("nio", "stream", "file")).equals(selection),
                selection);

        var defaults = mvc.perform(get(ROOT + "/java;version=25/sections/io")).andReturn().getResponse();
        var defaultSelection = mapper.readValue(defaults.getContentAsByteArray(), Selection.class);
        check("可选的章节参数和查询参数缺失时使用各自默认值",
                defaults.getStatus() == 200
                        && new Selection("java", "io", 25, 1, 0, List.of("general")).equals(defaultSelection),
                defaultSelection);

        var missing = mvc.perform(get(ROOT + "/java/sections/io;version=2")).andReturn();
        check("另一个路径段存在同名参数时，仍会对缺少的必需参数返回 400",
                missing.getResponse().getStatus() == 400
                        && missing.getResolvedException() instanceof MissingMatrixVariableException,
                missing.getResponse().getStatus());
    }

    @RestController
    static class CatalogController {
        @GetMapping(ROOT + "/{course}/sections/{section}")
        Selection selection(@PathVariable("course") String course, @PathVariable("section") String section,
                            @MatrixVariable(name = "version", pathVar = "course") int courseVersion,
                            @MatrixVariable(name = "version", pathVar = "section", defaultValue = "1") int sectionVersion,
                            @RequestParam(name = "version", defaultValue = "0") int requestedVersion,
                            @MatrixVariable(name = "tag", pathVar = "section", defaultValue = "general") List<String> tags) {
            return new Selection(course, section, courseVersion, sectionVersion, requestedVersion, tags);
        }
    }

    record Selection(String course, String section, int courseVersion, int sectionVersion,
                     int requestedVersion, List<String> tags) {}
}
