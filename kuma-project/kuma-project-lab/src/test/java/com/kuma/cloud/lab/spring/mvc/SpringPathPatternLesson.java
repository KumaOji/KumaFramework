package com.kuma.cloud.lab.spring.mvc;

import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.pattern.PathPatternParser;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 观察路径模式具体程度和剩余路径捕获。 */
public final class SpringPathPatternLesson {
    private static final String ROOT = "/lesson/paths";

    private SpringPathPatternLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new LessonController())
                .setPatternParser(new PathPatternParser()).build();
        verify(mvc, ROOT + "/latest", "literal");
        verify(mvc, ROOT + "/java", "segment java");
        verify(mvc, ROOT + "/java/streams", "tail [/java/streams]");
        verify(mvc, ROOT, "tail []");
    }

    private static void verify(MockMvc mvc, String path, String expectedBody) throws Exception {
        var response = mvc.perform(get(path)).andReturn().getResponse();
        check("选择最具体的可匹配路径，并提取对应变量",
                response.getStatus() == 200 && expectedBody.equals(response.getContentAsString()),
                path + " / " + response.getContentAsString());
    }

    @RestController
    static class LessonController {
        @GetMapping(ROOT + "/{*tail}")
        String tail(@PathVariable("tail") String tail) {
            return "tail [" + tail + "]";
        }

        @GetMapping(ROOT + "/{name}")
        String segment(@PathVariable("name") String name) {
            return "segment " + name;
        }

        @GetMapping(ROOT + "/latest")
        String latest() {
            return "literal";
        }
    }
}
