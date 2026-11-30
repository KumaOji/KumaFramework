package com.kuma.cloud.blog.service.impl;

import com.alicp.jetcache.CacheManager;
import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.kuma.boot.common.model.request.PageQuery;
import com.kuma.cloud.blog.domain.entity.Article;
import com.kuma.cloud.blog.domain.query.ArticleQuery;
import com.kuma.cloud.blog.mapper.ArticleMapper;
import com.kuma.cloud.blog.service.CategoryService;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ArticleListTest {
    @Test
    void retainsTotalsByDefaultAndHonorsOptOutWithStableOrder() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "articles"),
                Article.class);
        ArticleMapper mapper = mock(ArticleMapper.class);
        when(mapper.selectPage(any(), any())).thenAnswer(invocation -> {
            IPage<Article> page = invocation.getArgument(0);
            Wrapper<Article> query = invocation.getArgument(1);
            assertThat(query.getSqlSegment())
                    .contains("ORDER BY is_top DESC,publish_time DESC,create_time DESC,id DESC");
            assertThat(page.getSize()).isEqualTo(3);
            return page;
        });
        ArticleServiceImpl service = new ArticleServiceImpl(mapper, mock(CategoryService.class),
                mock(CacheManager.class));
        PageQuery page = new PageQuery();
        page.setPageSize(3);
        ArticleQuery query = new ArticleQuery();
        query.setStatus(1);

        assertThat(service.getArticleList(page, query).searchCount()).isTrue();
        query.setIncludeTotal(false);
        assertThat(service.getArticleList(page, query).searchCount()).isFalse();
    }
}
