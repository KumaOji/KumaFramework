package com.kuma.cloud.leetcode.p0058;

/**
 * 58. 最后一个单词的长度。最坏时间 O(n)，额外空间 O(1)。
 */
public class Solution {
    public int lengthOfLastWord(String s) {
        int index = s.length() - 1;
        // 从末尾跳过空格，直到找到最后一个单词的末尾。
        while (index >= 0 && s.charAt(index) == ' ') {
            index--;
        }

        int length = 0;
        while (index >= 0 && s.charAt(index) != ' ') {
            length++;
            index--;
        }
        return length;
    }
}
