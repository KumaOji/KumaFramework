package com.kuma.cloud.leetcode.p0066;

/**
 * 66. 加一。最坏时间 O(n)，除返回数组外额外空间 O(1)。
 */
public class Solution {
    public int[] plusOne(int[] digits) {
        // 从个位开始。遇到 9 就将它归零，并向左一位继续进位。
        for (int index = digits.length - 1; index >= 0; index--) {
            if (digits[index] < 9) {
                digits[index]++;
                return digits;
            }
            digits[index] = 0;
        }

        // 每位都是 9 时，结果多出一位。新数组余下的位置默认都是 0。
        int[] result = new int[digits.length + 1];
        result[0] = 1;
        return result;
    }
}
