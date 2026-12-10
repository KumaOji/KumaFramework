package com.kuma.cloud.leetcode.p0242;

/**
 * 242. 有效的字母异位词。输入使用小写英文字母，时间 O(n)，额外空间 O(1)。
 */
public class Solution {
    public boolean isAnagram(String s, String t) {
        if (s.length() != t.length()) {
            return false;
        }

        // 按 a 到 z 记录次数差。字符减去 'a' 就得到对应的下标。
        int[] counts = new int[26];
        for (int index = 0; index < s.length(); index++) {
            counts[s.charAt(index) - 'a']++;
            counts[t.charAt(index) - 'a']--;
        }
        for (int count : counts) {
            if (count != 0) {
                return false;
            }
        }
        return true;
    }
}
