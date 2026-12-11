package com.kuma.cloud.lab.spring.mvc;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.List;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 验证金额表单的类型转换、精度限制和精确的整数分输出。 */
public final class SpringMvcDecimalValidationLesson {
    private static final String PATH = "/lesson/fee";

    private SpringMvcDecimalValidationLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new FeeController()).build();
        var mapper = JsonMapper.builder().build();
        var valid = mvc.perform(post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .formField("amount", "12.34")).andReturn().getResponse();
        var result = mapper.readValue(valid.getContentAsByteArray(), FeeResult.class);
        check("表单金额可精确转成整数分",
                valid.getStatus() == 200 && Long.valueOf(1234).equals(result.cents()) && result.errors().isEmpty(),
                result);

        verifyRejected(mvc, mapper, "12.340", "Digits");
        verifyRejected(mvc, mapper, "0.00", "DecimalMin");
        verifyRejected(mvc, mapper, "twelve", "typeMismatch");
        verifyRejected(mvc, mapper, null, "NotNull");
    }

    private static void verifyRejected(MockMvc mvc, JsonMapper mapper, String amount, String code) throws Exception {
        var request = post(PATH).contentType(MediaType.APPLICATION_FORM_URLENCODED);
        if (amount != null) {
            request.formField("amount", amount);
        }
        var response = mvc.perform(request).andReturn().getResponse();
        var result = mapper.readValue(response.getContentAsByteArray(), FeeResult.class);
        check("金额不符合表单要求，返回对应的 400 错误",
                response.getStatus() == 400 && result.cents() == null && result.errors().equals(List.of(code)),
                List.of(String.valueOf(amount), result));
    }

    record FeeForm(@NotNull @Digits(integer = 6, fraction = 2) @DecimalMin("0.01") BigDecimal amount) {}

    record FeeResult(Long cents, List<String> errors) {}

    @RestController
    static class FeeController {
        @PostMapping(path = PATH, consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
        ResponseEntity<FeeResult> fee(@Valid @ModelAttribute("fee") FeeForm form, BindingResult binding) {
            if (binding.hasErrors()) {
                var codes = binding.getFieldErrors("amount").stream().map(error -> error.getCode()).toList();
                return ResponseEntity.badRequest().body(new FeeResult(null, codes));
            }
            long cents = form.amount().movePointRight(2).longValueExact();
            return ResponseEntity.ok(new FeeResult(cents, List.of()));
        }
    }
}
