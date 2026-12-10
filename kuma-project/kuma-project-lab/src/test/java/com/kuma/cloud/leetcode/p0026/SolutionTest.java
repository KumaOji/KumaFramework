package com.kuma.cloud.leetcode.p0026;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

class SolutionTest {
    @Test
    void keepsUniqueValuesInTheOriginalArrayPrefix() {
        int[] nums = {-5, -5, -1, -1, 0, 2, 2};

        int length = new Solution().removeDuplicates(nums);

        assertEquals(4, length);
        assertArrayEquals(new int[]{-5, -1, 0, 2}, Arrays.copyOf(nums, length));
    }
}
