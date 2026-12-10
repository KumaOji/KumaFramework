package com.kuma.cloud.lab.spring.mvc;

import org.springframework.context.MessageSource;
import org.springframework.context.support.StaticMessageSource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.i18n.AcceptHeaderLocaleResolver;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

/** 用 Accept-Language 选择 MVC 请求的语言与消息文本。 */
public final class SpringLocaleNegotiationLesson {
    private static final String PATH = "/lesson/greeting";
    private static final String MESSAGE = "lesson.title";

    private SpringLocaleNegotiationLesson() {}

    public static void main(String[] args) throws Exception {
        var messages = new StaticMessageSource();
        messages.addMessage(MESSAGE, Locale.CANADA_FRENCH, "Atelier Java");
        messages.addMessage(MESSAGE, Locale.FRENCH, "Cours de Java");
        messages.addMessage(MESSAGE, Locale.ENGLISH, "Java lesson");

        var locales = new AcceptHeaderLocaleResolver();
        locales.setSupportedLocales(List.of(Locale.CANADA_FRENCH, Locale.FRENCH, Locale.ENGLISH));
        locales.setDefaultLocale(Locale.ENGLISH);
        var mvc = MockMvcBuilders.standaloneSetup(new GreetingController(messages)).setLocaleResolver(locales).build();

        verify(mvc, "en;q=0.2, fr-CA;q=0.9", "fr-CA", "Atelier Java");
        verify(mvc, "fr-FR", "fr", "Cours de Java");
        verify(mvc, "de-DE", "en", "Java lesson");
    }

    private static void verify(MockMvc mvc, String acceptLanguage, String tag, String title) throws Exception {
        var response = mvc.perform(get(PATH).header(HttpHeaders.ACCEPT_LANGUAGE, acceptLanguage))
                .andReturn().getResponse();
        check("根据 Accept-Language 选择受支持的语言，并在响应中声明该语言",
                response.getStatus() == 200 && tag.equals(response.getHeader(HttpHeaders.CONTENT_LANGUAGE))
                        && title.equals(response.getContentAsString())
                        && response.getHeaders(HttpHeaders.VARY).contains(HttpHeaders.ACCEPT_LANGUAGE),
                acceptLanguage + " / " + response.getHeader(HttpHeaders.CONTENT_LANGUAGE)
                        + " / " + response.getContentAsString());
    }

    @RestController
    static class GreetingController {
        private final MessageSource messages;

        GreetingController(MessageSource messages) {
            this.messages = messages;
        }

        @GetMapping(PATH)
        ResponseEntity<String> greeting(Locale locale) {
            return ResponseEntity.ok()
                    .contentType(new MediaType(MediaType.TEXT_PLAIN, StandardCharsets.UTF_8))
                    .header(HttpHeaders.CONTENT_LANGUAGE, locale.toLanguageTag())
                    .varyBy(HttpHeaders.ACCEPT_LANGUAGE)
                    .body(messages.getMessage(MESSAGE, null, locale));
        }
    }
}
