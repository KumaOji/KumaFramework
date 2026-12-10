package com.kuma.cloud.lab.spring.aop;

import org.aopalliance.intercept.MethodInterceptor;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.aop.support.AopUtils;

import java.util.ArrayList;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照经过 Spring 代理的调用和目标对象内部的自调用。 */
public final class SpringProxyLesson {
    private SpringProxyLesson() {}

    public interface Greeting {
        String greet(String name);

        String welcome(String name);
    }

    static class GreetingService implements Greeting {
        @Override
        public String greet(String name) {
            return "你好，" + name;
        }

        @Override
        public String welcome(String name) {
            // 这里的 this 是目标对象，内部调用没有再次经过外面的代理。
            return this.greet(name) + "，欢迎学习 Spring";
        }

        public final String marker() {
            return "固定标记";
        }
    }

    public static void main(String[] args) {
        GreetingService target = new GreetingService();
        List<String> intercepted = new ArrayList<>();

        // 为现有对象创建接口代理。拦截器记录进入代理的方法名，再用 proceed 调用下一环和目标方法。
        ProxyFactory factory = new ProxyFactory(target);
        factory.addAdvice((MethodInterceptor) invocation -> {
            intercepted.add(invocation.getMethod().getName());
            return invocation.proceed();
        });
        Greeting proxy = (Greeting) factory.getProxy();
        check("默认使用 JDK 接口代理，可按 Greeting 接收",
                AopUtils.isJdkDynamicProxy(proxy) && !(proxy instanceof GreetingService), AopUtils.isJdkDynamicProxy(proxy));

        String greeting = proxy.greet("Ada");
        check("外部通过代理调用 greet 会执行拦截器",
                greeting.equals("你好，Ada") && intercepted.equals(List.of("greet")), intercepted);

        intercepted.clear();
        String welcome = proxy.welcome("Ada");
        check("自调用仍执行 greet 方法体，拦截器只记录 welcome",
                welcome.equals("你好，Ada，欢迎学习 Spring") && intercepted.equals(List.of("welcome")), intercepted);

        intercepted.clear();
        target.greet("Ada");
        check("直接调用目标对象，拦截记录为空", intercepted.isEmpty(), intercepted);

        // 类代理通过继承目标类拦截可重写方法，获取代理后仍可以用实现类类型。
        factory.setProxyTargetClass(true);
        GreetingService classProxy = (GreetingService) factory.getProxy();
        classProxy.greet("Ada");
        check("类代理拦截可重写方法", AopUtils.isCglibProxy(classProxy) && intercepted.equals(List.of("greet")),
                intercepted);

        // final 方法无法被子类重写，因此不会经过类代理的拦截器。这里的标记方法不读取实例字段。
        intercepted.clear();
        String marker = classProxy.marker();
        check("类代理无法拦截 final 方法", "固定标记".equals(marker) && intercepted.isEmpty(), intercepted);
    }
}
