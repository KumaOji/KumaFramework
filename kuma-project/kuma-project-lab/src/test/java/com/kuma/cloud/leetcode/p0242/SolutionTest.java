package com.kuma.cloud.leetcode.p0242;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SolutionTest {
    @Test
    void comparesCharacterCountsIncludingTheEndsOfTheAlphabet() {
        Solution solution = new Solution();

        assertTrue(solution.isAnagram("zaazz", "zzaza"));
        assertFalse(solution.isAnagram("zaazz", "zzaaa"));
    }
}
