package com.kuma.cloud.leetcode.p0217;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolutionTest {
    @Test
    void findsRepeatedValuesRegardlessOfPositionAndSign() {
        Solution solution = new Solution();

        assertTrue(solution.containsDuplicate(new int[]{-1_000_000_000, 0, 1_000_000_000, -1_000_000_000}));
        assertFalse(solution.containsDuplicate(new int[]{-1_000_000_000, 0, 1_000_000_000}));
    }
}
