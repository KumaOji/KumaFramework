package com.kuma.cloud.leetcode.p0026;

/**
 * 26. 删除有序数组中的重复项。时间 O(n)，额外空间 O(1)。
 */
public class Solution {
    public int removeDuplicates(int[] nums) {
        int write = 0;
        for (int value : nums) {
            // 有序数组的重复值相邻。用已保留的最后一个元素判断当前值是否见过。
            if (write == 0 || nums[write - 1] != value) {
                nums[write] = value;
                write++;
            }
        }
        // write 同时是下一个写入位置和有效前缀长度。
        return write;
    }
}
