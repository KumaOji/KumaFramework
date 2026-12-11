package com.kuma.cloud.lab.spring.mvc;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.WebDataBinder;
import org.springframework.web.bind.annotation.BindParam;
import org.springframework.web.bind.annotation.InitBinder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 用构造器把表单绑定到 record，观察字段别名、索引和失败结果。 */
public final class SpringMvcConstructorBindingLesson {
    private static final String PATH = "/lesson/search";

    private SpringMvcConstructorBindingLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new SearchController()).build();
        var mapper = JsonMapper.builder().build();
        var valid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("page-size", "2").formField("pageSize", "99")
                .formField("topics[1]", "Spring").formField("topics[0]", "Java")).andReturn().getResponse();
        var accepted = mapper.readValue(valid.getContentAsByteArray(), SearchResult.class);
        check("构造器按别名取到页大小，列表按索引排序",
                valid.getStatus() == 200 && Integer.valueOf(2).equals(accepted.pageSize())
                        && accepted.topics().equals(List.of("Java", "Spring")) && accepted.errors().isEmpty(),
                accepted);

        var malformed = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("page-size", "many").formField("topics[0]", "Java")).andReturn().getResponse();
        var failedBinding = mapper.readValue(malformed.getContentAsByteArray(), SearchResult.class);
        check("转换失败记录表单字段的 typeMismatch，空组件同时触发 NotNull",
                malformed.getStatus() == 400 && failedBinding.errors().size() == 2
                        && failedBinding.errors().containsAll(List.of("page-size=typeMismatch", "pageSize=NotNull")),
                failedBinding);

        var invalid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("page-size", "0").formField("topics[0]", "Java")).andReturn().getResponse();
        var failedValidation = mapper.readValue(invalid.getContentAsByteArray(), SearchResult.class);
        check("数字可转换但小于最小值时，校验报告 record 组件名",
                invalid.getStatus() == 400 && failedValidation.errors().equals(List.of("pageSize=Min")),
                failedValidation);

        var missing = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("pageSize", "2").formField("topics[0]", "Java")).andReturn().getResponse();
        var missingAlias = mapper.readValue(missing.getContentAsByteArray(), SearchResult.class);
        check("缺少参数别名时，只提交组件名也不会填入页大小",
                missing.getStatus() == 400 && missingAlias.errors().equals(List.of("pageSize=NotNull")),
                missingAlias);
    }

    record SearchForm(@BindParam("page-size") @NotNull @Min(1) Integer pageSize,
                      @NotEmpty List<@NotBlank String> topics) {}

    record SearchResult(Integer pageSize, List<String> topics, List<String> errors) {}

    @RestController
    static class SearchController {
        @InitBinder("search")
        void configureSearch(WebDataBinder binder) {
            // 使用构造器绑定，没有为请求开放额外的属性写入。
            binder.setDeclarativeBinding(true);
        }

        @PostMapping(path = PATH, consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
        ResponseEntity<SearchResult> search(@Valid @ModelAttribute("search") SearchForm form, BindingResult binding) {
            if (binding.hasErrors()) {
                var errors = binding.getFieldErrors().stream()
                        .map(error -> error.getField() + "=" + error.getCode()).toList();
                return ResponseEntity.badRequest().body(new SearchResult(null, List.of(), errors));
            }
            return ResponseEntity.ok(new SearchResult(form.pageSize(), form.topics(), List.of()));
        }
    }
}
