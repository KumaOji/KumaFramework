package com.kuma.cloud.blog.service.impl;

import com.alicp.jetcache.autoconfigure.JetCacheAutoConfiguration;
import com.kuma.cloud.blog.domain.entity.Article;
import com.kuma.cloud.blog.domain.entity.Category;
import com.kuma.cloud.blog.domain.vo.CategoryArticleCountVO;
import com.kuma.cloud.blog.mapper.ArticleMapper;
import com.kuma.cloud.blog.mapper.CategoryMapper;
import com.kuma.cloud.blog.service.ArticleService;
import com.kuma.cloud.blog.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.boot.autoconfigure.AutoConfigurations;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArticleCacheTest {
    private final ArticleMapper articleMapper = mock(ArticleMapper.class);
    private final CategoryMapper categoryMapper = mock(CategoryMapper.class);
    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withConfiguration(AutoConfigurations.of(JetCacheAutoConfiguration.class))
            .withPropertyValues("jetcache.local.default.type=linkedhashmap",
                    "jetcache.local.default.keyConvertor=fastjson2")
            .withBean(ArticleMapper.class, () -> articleMapper)
            .withBean(CategoryMapper.class, () -> categoryMapper)
            .withUserConfiguration(ArticleServiceImpl.class, CategoryServiceImpl.class);

    @Test
    void refreshesDetailsAndCountsOnlyAfterSuccessfulCommit() {
        Category category = category(1L, null);
        when(categoryMapper.selectList(any())).thenReturn(List.of(category));
        when(articleMapper.selectById(7L)).thenReturn(article("Before"), article("After"));
        when(articleMapper.selectCategoryArticleCounts()).thenReturn(List.of(count(1L))).thenReturn(List.of(count(2L)));
        when(articleMapper.updateById(any(Article.class))).thenReturn(1);

        runner.run(context -> {
            assertThat(context).hasNotFailed();
            ArticleService service = context.getBean(ArticleService.class);
            assertCachedArticle(service, "Before", 1L);
            runUpdate(service, false);
            assertCachedArticle(service, "Before", 1L);
            runUpdate(service, true);
            assertCachedArticle(service, "After", 2L);
            verify(articleMapper, times(2)).selectById(7L);
            verify(articleMapper, times(2)).selectCategoryArticleCounts();
            verify(categoryMapper).selectList(any());
        });
    }

    @Test
    void categoryFilterReusesCategoryListCache() {
        when(categoryMapper.selectList(any()))
                .thenReturn(List.of(category(1L, null), category(2L, 1L), category(3L, 2L)));
        runner.run(context -> {
            assertThat(context).hasNotFailed();
            CategoryService service = context.getBean(CategoryService.class);
            assertThat(service.getCategoryList()).hasSize(3);
            assertThat(service.getSelfAndDescendantIds(1L)).containsExactly(1L, 2L, 3L);
            assertThat(service.getSelfAndDescendantIds(2L)).containsExactly(2L, 3L);
            verify(categoryMapper).selectList(any());
        });
    }

    private static void runUpdate(ArticleService service, boolean commit) {
        Article update = article("After");
        update.setId(7L);
        TransactionSynchronizationManager.setActualTransactionActive(true);
        TransactionSynchronizationManager.initSynchronization();
        try {
            assertThat(service.updateArticle(update)).isTrue();
            assertCachedArticle(service, "Before", 1L);
            List<TransactionSynchronization> callbacks = TransactionSynchronizationManager.getSynchronizations();
            if (commit) {
                callbacks.forEach(TransactionSynchronization::afterCommit);
            }
            callbacks.forEach(callback -> callback.afterCompletion(commit
                    ? TransactionSynchronization.STATUS_COMMITTED : TransactionSynchronization.STATUS_ROLLED_BACK));
        } finally {
            TransactionSynchronizationManager.clearSynchronization();
            TransactionSynchronizationManager.setActualTransactionActive(false);
        }
    }

    private static void assertCachedArticle(ArticleService service, String title, long count) {
        assertThat(service.getArticleById(7L).getTitle()).isEqualTo(title);
        assertThat(service.getCategoryArticleCounts()).singleElement()
                .extracting(CategoryArticleCountVO::getCount).isEqualTo(count);
    }

    private static Article article(String title) {
        Article article = new Article();
        article.setTitle(title);
        return article;
    }

    private static Category category(Long id, Long parentId) {
        Category category = new Category();
        category.setId(id);
        category.setParentId(parentId);
        category.setName("Category " + id);
        return category;
    }

    private static CategoryArticleCountVO count(long count) {
        CategoryArticleCountVO value = new CategoryArticleCountVO();
        value.setCategoryId(1L);
        value.setCount(count);
        return value;
    }
}
