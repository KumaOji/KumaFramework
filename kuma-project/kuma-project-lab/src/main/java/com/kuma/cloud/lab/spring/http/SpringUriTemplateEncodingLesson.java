package com.kuma.cloud.lab.spring.http;

import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Map;

import static com.kuma.cloud.lab.support.LabExperimentSupport.check;

/** 对照模板变量的严格编码、展开后编码与保留已编码的 URI。 */
public final class SpringUriTemplateEncodingLesson {
    private SpringUriTemplateEncodingLesson() {}

    public static void main(String[] args) {
        var template = UriComponentsBuilder.fromUriString("https://example.test")
                .path("/courses/{slug}").queryParam("q", "{term}").queryParam("page", 2);
        var variables = Map.of("slug", "java/spring", "term", "C++ & Java");

        // 先标记模板需要编码，再展开原始变量值。变量里的分隔符会作为数据编码。
        URI strict = template.cloneBuilder().encode().buildAndExpand(variables).toUri();
        check("变量中的斜杠保持在一个路径段内，加号和 & 保持在同一个查询值内",
                strict.getRawPath().equals("/courses/java%2Fspring")
                        && strict.getRawQuery().equals("q=C%2B%2B%20%26%20Java&page=2"),
                strict);

        // 展开后按 URI 组件编码，组件允许的保留字符会留下来，例如路径斜杠和查询值里的加号。
        URI expandedFirst = template.buildAndExpand(variables).encode().toUri();
        check("先展开再编码时，斜杠成为路径分隔符，查询值保留字面加号",
                expandedFirst.getRawPath().equals("/courses/java/spring")
                        && expandedFirst.getRawQuery().equals("q=C++%20%26%20Java&page=2"),
                expandedFirst);

        URI withPage = UriComponentsBuilder.fromUri(strict).replaceQueryParam("page", 3).build(true).toUri();
        check("从已编码的 URI 修改页码，原路径和值的百分号转义保留",
                withPage.getRawPath().equals(strict.getRawPath())
                        && withPage.getRawQuery().equals("q=C%2B%2B%20%26%20Java&page=3"),
                List.of(strict, withPage));
    }
}
