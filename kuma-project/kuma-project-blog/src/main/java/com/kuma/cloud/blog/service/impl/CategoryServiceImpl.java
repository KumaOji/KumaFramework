package com.kuma.cloud.blog.service.impl;

import com.alicp.jetcache.CacheManager;
import com.alicp.jetcache.anno.CacheType;
import com.alicp.jetcache.template.QuickConfig;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.kuma.cloud.blog.domain.entity.Category;
import com.kuma.cloud.blog.domain.vo.CategoryVO;
import com.kuma.cloud.blog.mapper.CategoryMapper;
import com.kuma.cloud.blog.service.CategoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CategoryServiceImpl implements CategoryService {

    private static final QuickConfig CATEGORY_LIST_CACHE = QuickConfig.newBuilder("category:list")
            .cacheType(CacheType.LOCAL).expire(Duration.ofHours(1)).penetrationProtect(true).build();

    private final CategoryMapper categoryMapper;
    private final CacheManager cacheManager;

    @Override
    public List<CategoryVO> getCategoryList() {
        return cacheManager.<String, List<CategoryVO>>getOrCreateCache(CATEGORY_LIST_CACHE)
                .computeIfAbsent("all", key -> loadCategoryList());
    }

    private List<CategoryVO> loadCategoryList() {
        List<Category> categories = categoryMapper.selectList(
                new LambdaQueryWrapper<Category>().orderByAsc(Category::getSortOrder));
        // O(N) lookup map: id → Category
        Map<Long, Category> idMap = categories.stream()
                .collect(Collectors.toMap(Category::getId, c -> c));
        return categories.stream().map(cat -> {
            CategoryVO vo = new CategoryVO();
            BeanUtils.copyProperties(cat, vo);
            vo.setFullPath(buildFullPath(cat, idMap));
            return vo;
        }).toList();
    }

    @Override
    public CategoryVO getCategoryById(Long id) {
        Category cat = categoryMapper.selectById(id);
        if (cat == null) return null;
        CategoryVO vo = new CategoryVO();
        BeanUtils.copyProperties(cat, vo);
        return vo;
    }

    @Override
    public List<Long> getSelfAndDescendantIds(Long categoryId) {
        return getSelfAndDescendantIds(categoryId, getCategoryList(),
                CategoryVO::getId, CategoryVO::getParentId);
    }

    @Override
    public List<Long> getSelfAndDescendantIds(Long categoryId, List<Category> allCategories) {
        return getSelfAndDescendantIds(categoryId, allCategories,
                Category::getId, Category::getParentId);
    }

    private <T> List<Long> getSelfAndDescendantIds(Long categoryId, List<T> categories,
            Function<T, Long> id, Function<T, Long> parentId) {
        Map<Long, List<Long>> childrenMap = new HashMap<>(categories.size() * 2);
        for (T category : categories) {
            Long parent = parentId.apply(category);
            if (parent != null) {
                childrenMap.computeIfAbsent(parent, key -> new ArrayList<>()).add(id.apply(category));
            }
        }
        List<Long> result = new ArrayList<>();
        result.add(categoryId);
        collectDescendantIds(categoryId, childrenMap, result);
        return result;
    }

    private void collectDescendantIds(Long parentId, Map<Long, List<Long>> childrenMap, List<Long> result) {
        List<Long> children = childrenMap.get(parentId);
        if (children == null) return;
        for (Long childId : children) {
            result.add(childId);
            collectDescendantIds(childId, childrenMap, result);
        }
    }

    // O(N) full-path build: walk up via id→Category map
    private String buildFullPath(Category cat, Map<Long, Category> idMap) {
        LinkedList<String> parts = new LinkedList<>();
        Category cur = cat;
        while (cur != null) {
            parts.addFirst(cur.getName());
            cur = cur.getParentId() != null ? idMap.get(cur.getParentId()) : null;
        }
        return String.join(" / ", parts);
    }
}
