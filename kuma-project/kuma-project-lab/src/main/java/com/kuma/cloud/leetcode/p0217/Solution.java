package com.kuma.cloud.leetcode.p0217;

import java.util.HashSet;
import java.util.Set;

/**
 * 217. 存在重复元素。平均时间 O(n)，额外空间 O(n)。
 */
public class Solution {
    public boolean containsDuplicate(int[] nums) {
        Set<Integer> seen = new HashSet<>();
        for (int number : nums) {
            // Set.add 返回 false，表示这个值此前已经加入集合。
            if (!seen.add(number)) {
                return true;
            }
        }
        return false;
    }
}
