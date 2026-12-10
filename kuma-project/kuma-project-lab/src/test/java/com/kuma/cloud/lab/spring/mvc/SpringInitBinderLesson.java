package com.kuma.cloud.lab.spring.mvc;

import com.kuma.cloud.lab.spring.validation.SpringDataBindingLesson.EnrollmentForm;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.beans.PropertyEditorSupport;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 通过实际 MVC 表单请求观察字段白名单、自定义日期格式与类型错误。 */
public final class SpringInitBinderLesson {
    private static final String PATH = "/lesson/enrollment";

    private SpringInitBinderLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new EnrollmentController()).build();
        var mapper = JsonMapper.builder().build();
        var valid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("learner", "Ada").formField("startDate", "29/02/2028")
                .formField("status", "approved")).andReturn().getResponse();
        var accepted = mapper.readValue(valid.getContentAsByteArray(), FormResult.class);
        // MVC 也可能把请求头带入绑定，因此只检查实验关注的状态字段是否被过滤。
        check("表单接受自定义日期格式，业务状态字段被抑制",
                valid.getStatus() == 200 && "Ada".equals(accepted.learner())
                        && "2028-02-29".equals(accepted.startDate()) && "draft".equals(accepted.status())
                        && accepted.suppressed().contains("status") && accepted.errors().isEmpty(),
                accepted);

        var invalid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("learner", "Ada").formField("startDate", "29/02/2027")).andReturn().getResponse();
        var rejected = mapper.readValue(invalid.getContentAsByteArray(), FormResult.class);
        check("严格格式拒绝不存在的日期，并在 BindingResult 中报告类型错误",
                invalid.getStatus() == 400 && rejected.startDate() == null
                        && rejected.errors().equals(List.of("startDate=typeMismatch")), rejected);
    }

    @RestController
    static class EnrollmentController {
        private static final DateTimeFormatter FORM_DATE =
                DateTimeFormatter.ofPattern("dd/MM/uuuu").withResolverStyle(ResolverStyle.STRICT);

        @InitBinder("enrollment")
        void configureEnrollment(WebDataBinder binder) {
            binder.setAllowedFields("learner", "startDate");
            binder.registerCustomEditor(LocalDate.class, "startDate", new PropertyEditorSupport() {
                @Override
                public void setAsText(String text) {
                    try {
                        setValue(LocalDate.parse(text, FORM_DATE));
                    } catch (DateTimeParseException invalidDate) {
                        // PropertyEditor 用 IllegalArgumentException 表达无法转换的文本。
                        throw new IllegalArgumentException("请输入 dd/MM/uuuu 格式的有效日期", invalidDate);
                    }
                }
            });
        }

        @PostMapping(path = PATH, consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
        ResponseEntity<FormResult> submit(@ModelAttribute("enrollment") EnrollmentForm form, BindingResult binding) {
            LocalDate start = form.getStartDate();
            var response = new FormResult(form.getLearner(), start == null ? null : start.toString(), form.getStatus(),
                    List.of(binding.getSuppressedFields()),
                    binding.getFieldErrors().stream().map(error -> error.getField() + "=" + error.getCode()).toList());
            return binding.hasErrors() ? ResponseEntity.badRequest().body(response) : ResponseEntity.ok(response);
        }
    }

    record FormResult(String learner, String startDate, String status, List<String> suppressed, List<String> errors) {}
}
