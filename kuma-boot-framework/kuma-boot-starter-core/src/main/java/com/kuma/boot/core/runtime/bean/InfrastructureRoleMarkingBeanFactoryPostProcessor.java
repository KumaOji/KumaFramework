package com.kuma.boot.core.runtime.bean;

import org.springframework.beans.BeansException;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.core.PriorityOrdered;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * 将Spring Cloud Commons及Spring Boot Cache等基础设施bean标记为ROLE_INFRASTRUCTURE，
 * 避免BeanPostProcessorChecker在BPP注册阶段对这些无需AOP代理的bean发出WARN日志。
 *
 * Micrometer 或 JCache 的后处理器在注册阶段触发属性绑定，提前加载 Spring Cloud 的
 * BindHandlerAdvisor 及其依赖。仅标记已知的基础设施，不改变业务 Bean 的代理行为。
 */
@Component
public class InfrastructureRoleMarkingBeanFactoryPostProcessor implements BeanFactoryPostProcessor, PriorityOrdered {

    private static final Set<String> INFRASTRUCTURE_BEAN_NAMES = Set.of(
            "org.springframework.cloud.commons.config.CommonsConfigAutoConfiguration",
            "org.springframework.cloud.client.loadbalancer.LoadBalancerDefaultMappingsProviderAutoConfiguration",
            "loadBalancerClientsDefaultsMappingsProvider",
            "defaultsBindHandlerAdvisor",
            "spring.cache-org.springframework.boot.cache.autoconfigure.CacheProperties"
    );

    @Override
    public void postProcessBeanFactory(ConfigurableListableBeanFactory beanFactory) throws BeansException {
        for (String beanName : INFRASTRUCTURE_BEAN_NAMES) {
            if (beanFactory.containsBeanDefinition(beanName)) {
                beanFactory.getBeanDefinition(beanName).setRole(BeanDefinition.ROLE_INFRASTRUCTURE);
            }
        }
    }

    @Override
    public int getOrder() {
        return PriorityOrdered.HIGHEST_PRECEDENCE;
    }
}
