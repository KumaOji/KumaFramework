package com.kuma.cloud.lab;

import com.kuma.cloud.lab.mysql.MysqlAdvancedLearningDemo;
import com.kuma.cloud.lab.mysql.controller.MysqlAdvancedLabController;
import com.kuma.cloud.lab.mysql.controller.MysqlLabController;
import com.kuma.cloud.lab.redis.controller.RedisAdvancedLabController;
import com.kuma.cloud.lab.redis.controller.RedisTestController;
import com.kuma.cloud.lab.concurrent.pool.controller.ThreadPoolLabController;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import tools.jackson.databind.json.JsonMapper;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdvancedLabControllerTest {
    @Test
    void httpScenarioSerializesEvidenceAndChecks() throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new ThreadPoolLabController()).build();
        var response = mvc.perform(post("/lab/threadpool/scenario")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var document = JsonMapper.builder().build().readTree(response);
        // Use recursive lookup because the shared Result envelope owns its nesting.
        assertNotNull(document.findValue("checks"));
        assertEquals(6, document.findValue("steps").size());
        assertTrue(document.findValue("checks").path("workerContextRestored").asBoolean());
    }
    @Test
    void isolatedTransactionConfigurationCannotLeakIntoBootComponentScan() {
        var scanner = new ClassPathScanningCandidateComponentProvider(true);
        var mysqlComponents = scanner.findCandidateComponents("com.kuma.cloud.lab.mysql").stream()
                .map(bean -> bean.getBeanClassName()).toList();
        assertTrue(mysqlComponents.contains(MysqlLabController.class.getName()));
        assertTrue(mysqlComponents.contains(MysqlAdvancedLabController.class.getName()));
        assertFalse(mysqlComponents.contains(MysqlAdvancedLearningDemo.TxConfiguration.class.getName()));
        var redisControllers = scanner.findCandidateComponents("com.kuma.cloud.lab.redis.controller").stream()
                .map(bean -> bean.getBeanClassName()).toList();
        assertTrue(redisControllers.contains(RedisTestController.class.getName()));
        assertTrue(redisControllers.contains(RedisAdvancedLabController.class.getName()));
        assertTrue(scanner.findCandidateComponents("com.kuma.cloud.lab.concurrent.pool.controller").stream()
                .anyMatch(bean -> ThreadPoolLabController.class.getName().equals(bean.getBeanClassName())));
    }
}
