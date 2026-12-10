package com.kuma.cloud.leetcode.p0058;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SolutionTest {
    @Test
    void skipsTrailingSpacesAndStopsAtTheWordBoundary() {
        Solution solution = new Solution();

        assertEquals(1, solution.lengthOfLastWord("word   B   "));
        assertEquals(7, solution.lengthOfLastWord("letters"));
    }
}
