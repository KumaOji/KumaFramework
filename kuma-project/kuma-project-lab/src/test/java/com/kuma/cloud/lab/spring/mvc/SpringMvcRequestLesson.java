package com.kuma.cloud.lab.spring.mvc;

import com.kuma.cloud.lab.spring.architecture.InMemoryOrderRepository;
import com.kuma.cloud.lab.spring.architecture.OrderApplicationService;
import com.kuma.cloud.lab.spring.config.SpringLabConfiguration;
import com.kuma.cloud.lab.spring.config.SpringLabProperties;
import com.kuma.cloud.lab.spring.controller.SpringLabController;
import com.kuma.cloud.lab.spring.ioc.MessageService;
import com.kuma.cloud.lab.spring.ioc.PlainMessageRenderer;
import com.kuma.cloud.lab.spring.listener.SpringLabEventListener;
import com.kuma.cloud.lab.spring.service.impl.SpringLabServiceImpl;
import com.kuma.cloud.lab.spring.support.SpringLabEventHistory;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import tools.jackson.databind.json.JsonMapper;

import java.net.URI;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 在 MockMvc 中运行项目原有 Controller、Service 和事件监听器，比较三类请求失败。 */
public final class SpringMvcRequestLesson {
    private static final String URL = "/lab/spring/events/publish";
    private static final JsonMapper JSON = JsonMapper.builder().build();

    private SpringMvcRequestLesson() {}

    public static void main(String[] args) throws Exception {
        try (var context = new AnnotationConfigApplicationContext(
                SpringLabConfiguration.class, SpringLabProperties.class, SpringLabController.class,
                SpringLabServiceImpl.class, MessageService.class, PlainMessageRenderer.class,
                OrderApplicationService.class, InMemoryOrderRepository.class, SpringLabEventHistory.class,
                SpringLabEventListener.class)) {
            // MockMvc 让真正的 DispatcherServlet 处理模拟请求，省去监听端口和启动整个 LabApplication。
            var controller = context.getBean(SpringLabController.class);
            MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
            var history = context.getBean(SpringLabEventHistory.class);

            MvcResult success = submit(mvc, MediaType.APPLICATION_JSON, "{\"username\":\"Ada\"}");
            var response = JSON.readTree(success.getResponse().getContentAsString());
            check("合法 JSON 绑定 DTO，source 使用默认值，服务发布事件",
                    success.getResponse().getStatus() == 200
                            && "LabUserRegisteredEvent(username=Ada)".equals(response.path("data").path("publishedEvent").stringValue())
                            && history.handledEvents().size() == 1
                            && history.handledEvents().getFirst().endsWith("username=Ada, source=lab-api"),
                    history.handledEvents());

            // 三个错误在不同阶段发生。状态码相同的 400 也需要看异常类型才能定位原因。
            expectFailure("空白用户名在 DTO 校验阶段失败", submit(mvc, MediaType.APPLICATION_JSON, "{\"username\":\" \"}"),
                    400, MethodArgumentNotValidException.class);
            expectFailure("畸形 JSON 在反序列化阶段失败", submit(mvc, MediaType.APPLICATION_JSON, "{\"username\":"),
                    400, HttpMessageNotReadableException.class);
            expectFailure("将 JSON 误标成 text/plain 无法选择合适的消息转换器",
                    submit(mvc, MediaType.TEXT_PLAIN, "{\"username\":\"Ada\"}"), 415, HttpMediaTypeNotSupportedException.class);

            // 独立 MockMvc 显式装入 Advice。把稳定的字段名和状态码给客户端，解析错误仍走默认处理链。
            MockMvc withAdvice = MockMvcBuilders.standaloneSetup(controller).setControllerAdvice(new LessonErrors()).build();
            MvcResult invalid = submit(withAdvice, MediaType.APPLICATION_JSON, "{\"username\":\" \"}");
            var problem = JSON.readTree(invalid.getResponse().getContentAsString());
            check("Advice 将校验错误转换为带字段名的 ProblemDetail",
                    invalid.getResponse().getStatus() == 400
                            && MediaType.APPLICATION_PROBLEM_JSON.isCompatibleWith(
                                    MediaType.parseMediaType(invalid.getResponse().getContentType()))
                            && "urn:kuma:lab:invalid-input".equals(problem.path("type").stringValue())
                            && "username".equals(problem.path("fields").path(0).stringValue()), problem);
            expectFailure("只处理 DTO 校验错误的 Advice 不接管 JSON 解析错误",
                    submit(withAdvice, MediaType.APPLICATION_JSON, "{\"username\":"),
                    400, HttpMessageNotReadableException.class);
            check("无效请求都没有进入事件发布业务", history.handledEvents().size() == 1, history.handledEvents());
        }
    }

    private static MvcResult submit(MockMvc mvc, MediaType type, String body) throws Exception {
        return mvc.perform(post(URL).contentType(type).content(body)).andReturn();
    }

    private static void expectFailure(String label, MvcResult result, int expectedStatus, Class<?> expectedType) {
        int status = result.getResponse().getStatus();
        Exception error = result.getResolvedException();
        check(label, status == expectedStatus && expectedType.isInstance(error),
                status + " / " + (error == null ? "无异常" : error.getClass().getSimpleName()));
    }

    @RestControllerAdvice
    static class LessonErrors {
        @ExceptionHandler(MethodArgumentNotValidException.class)
        ProblemDetail validationFailed(MethodArgumentNotValidException error) {
            var problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "请检查请求字段");
            problem.setType(URI.create("urn:kuma:lab:invalid-input"));
            problem.setProperty("fields", error.getBindingResult().getFieldErrors().stream()
                    .map(field -> field.getField()).distinct().sorted().toList());
            return problem;
        }
    }
}
