package com.kuma.cloud.leetcode.p0088;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SolutionTest {
    @Test
    void mergesInPlaceAndKeepsZerosFromTheInput() {
        int[] nums1 = {-4, 0, 2, 0, 0};
        int[] nums2 = {-1, 0};

        new Solution().merge(nums1, 3, nums2, 2);

        assertArrayEquals(new int[]{-4, -1, 0, 0, 2}, nums1);
        assertArrayEquals(new int[]{-1, 0}, nums2);
    }
}
