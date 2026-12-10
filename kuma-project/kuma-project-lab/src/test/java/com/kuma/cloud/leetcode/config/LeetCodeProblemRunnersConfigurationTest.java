package com.kuma.cloud.leetcode.config;

import com.kuma.cloud.lab.LabApplication;
import com.kuma.cloud.leetcode.controller.LeetCodeTestController;
import com.kuma.cloud.leetcode.runner.LeetCodeProblemRunner;
import com.kuma.cloud.leetcode.support.LeetCodeCompareUtils;
import org.junit.jupiter.api.Test;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class LeetCodeProblemRunnersConfigurationTest {

    @Test
    void newProblemsAreRegisteredAndTheirBuiltInCasesPass() {
        List<LeetCodeProblemRunner> runners = new LeetCodeProblemRunnersConfiguration()
                .leetCodeProblemRunners(
                        new LeetCodeBasicProblemRunnersConfiguration().leetCodeBasicProblemRunners(),
                        new LeetCodeStructureProblemRunnersConfiguration().leetCodeStructureProblemRunners());
        Map<Integer, LeetCodeProblemRunner> byNumber = runners.stream()
                .collect(Collectors.toMap(LeetCodeProblemRunner::number, Function.identity()));
        assertEquals(35, byNumber.size());
        for (int number : List.of(11, 26, 33, 58, 66, 88, 121, 198, 217, 242, 704)) {
            LeetCodeProblemRunner runner = byNumber.get(number);
            assertNotNull(runner, "Missing problem " + number);
            assertEquals(4, runner.testCases().size());
            runner.testCases().forEach(testCase -> assertTrue(
                    LeetCodeCompareUtils.equals(testCase.expected(), runner.solve(testCase.input())),
                    "Problem " + number + ": " + testCase.name()));
        }
    }

    @Test
    void exposesNewProblemsAndInPlaceResultsThroughLabEndpoints() throws Exception {
        String leetCodePackage = "com.kuma.cloud.leetcode";
        assertTrue(List.of(LabApplication.class.getAnnotation(ComponentScan.class).basePackages()).contains(leetCodePackage));
        assertTrue(List.of(LabApplication.class.getAnnotation(ConfigurationPropertiesScan.class).basePackages())
                .contains(leetCodePackage));

        try (var context = new AnnotationConfigApplicationContext(leetCodePackage)) {
            var mvc = MockMvcBuilders.standaloneSetup(context.getBean(LeetCodeTestController.class)).build();
            var mapper = JsonMapper.builder().build();
            var problem = mvc.perform(get("/lab/leetcode/problems/26"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertEquals(26, mapper.readTree(problem).findValue("number").asInt());

            var run = mvc.perform(post("/lab/leetcode/run/26")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"input":{"nums":[1,1,2,2,5]}}
                                    """))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            assertEquals(mapper.readTree("""
                    {"length":3,"nums":[1,2,5]}
                    """), mapper.readTree(run).findValue("output"));

            var scenario = mvc.perform(post("/lab/leetcode/scenario"))
                    .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
            var report = mapper.readTree(scenario);
            var failedProblems = new ArrayList<Integer>();
            for (var result : report.findValue("problems")) {
                if (!result.get("passed").asBoolean()) {
                    failedProblems.add(result.get("number").asInt());
                }
            }
            assertEquals(35, report.findValue("totalProblems").asInt());
            assertEquals(35, report.findValue("passedProblems").asInt(), "Failed problems: " + failedProblems);
            assertEquals(report.findValue("totalCases").asInt(), report.findValue("passedCases").asInt());
        }
    }
}
