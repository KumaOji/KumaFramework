package com.kuma.cloud.leetcode.p0066;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class SolutionTest {
    @Test
    void carriesThroughMoreDigitsThanAnIntegerTypeCanRepresent() {
        int[] digits = new int[100];
        Arrays.fill(digits, 9);
        int[] expected = new int[101];
        expected[0] = 1;

        assertArrayEquals(expected, new Solution().plusOne(digits));
    }
}
