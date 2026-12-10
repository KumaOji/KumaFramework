package com.kuma.cloud.lab.spring.mvc;

import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.servlet.view.RedirectView;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/** 用同一个 MockMvc 会话验证 Flash 属性只由匹配的重定向请求消费一次。 */
public final class SpringFlashAttributesLesson {
    private static final String ENROLL = "/lesson/enroll";
    private static final String RECEIPT = "/lesson/receipt";
    private static final String NOTICE = "notice";

    private SpringFlashAttributesLesson() {}

    public static void main(String[] args) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new EnrollmentController()).build();
        var posted = mvc.perform(post(ENROLL)).andReturn();
        String location = posted.getResponse().getRedirectedUrl();
        var session = (MockHttpSession) posted.getRequest().getSession(false);
        check("POST 返回 303，普通属性进入重定向 URL，提示保存在 FlashMap",
                posted.getResponse().getStatus() == 303 && (RECEIPT + "?id=42").equals(location)
                        && "enrolled".equals(posted.getFlashMap().get(NOTICE)) && session != null, location);

        // 同一个会话内，路径相同但查询参数不匹配的请求不会消费这条提示。
        var different = mvc.perform(get(RECEIPT).queryParam("id", "99").session(session)).andReturn().getResponse();
        var redirected = mvc.perform(get(location).session(session)).andReturn().getResponse();
        var refreshed = mvc.perform(get(location).session(session)).andReturn().getResponse();
        check("只有第一个匹配的 GET 能读到提示，刷新后提示已消费",
                different.getStatus() == 200 && "receipt 99".equals(different.getContentAsString())
                        && redirected.getStatus() == 200 && "receipt 42 / enrolled".equals(redirected.getContentAsString())
                        && refreshed.getStatus() == 200 && "receipt 42".equals(refreshed.getContentAsString()),
                redirected.getContentAsString() + " / " + refreshed.getContentAsString());
    }

    @Controller
    static class EnrollmentController {
        @PostMapping(ENROLL)
        RedirectView enroll(RedirectAttributes attributes) {
            attributes.addAttribute("id", 42);
            attributes.addFlashAttribute(NOTICE, "enrolled");
            var redirect = new RedirectView(RECEIPT, true);
            redirect.setStatusCode(HttpStatus.SEE_OTHER);
            return redirect;
        }

        @GetMapping(RECEIPT)
        @ResponseBody
        String receipt(@RequestParam("id") int id, Model model) {
            Object notice = model.getAttribute(NOTICE);
            return "receipt " + id + (notice == null ? "" : " / " + notice);
        }
    }
}
