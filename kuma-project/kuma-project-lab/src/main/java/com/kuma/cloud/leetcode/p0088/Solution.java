package com.kuma.cloud.leetcode.p0088;

/**
 * 88. 合并两个有序数组。时间 O(m + n)，额外空间 O(1)。
 */
public class Solution {
    public void merge(int[] nums1, int m, int[] nums2, int n) {
        int left = m - 1;
        int right = n - 1;
        int write = m + n - 1;

        // 每次从两段未合并数据中取最大的值，从后往前填，保留 nums1 中尚未读取的元素。
        while (right >= 0) {
            if (left >= 0 && nums1[left] > nums2[right]) {
                nums1[write] = nums1[left];
                left--;
            } else {
                nums1[write] = nums2[right];
                right--;
            }
            write--;
        }
        // nums2 耗尽后，nums1 尚未读取的元素已经在正确位置。
    }
}
