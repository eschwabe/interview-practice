#include <algorithm>

#include "check.h"

#define main example_main
#include "../most_water.cpp"
#undef main

int main() {
    vector<int> example = {1,8,6,2,5,4,8,3,7};
    CHECK_EQUAL(49, Solution().maxArea(example), example);

    for(int i = 0; i < 500; ++i) {
        vector<int> height = RandomInts(RandomInt(0, 9), 0, 12);
        int expected = 0;
        for(size_t left = 0; left < height.size(); ++left) {
            for(size_t right = left + 1; right < height.size(); ++right) {
                expected = max(expected, static_cast<int>(right - left) * min(height[left], height[right]));
            }
        }
        CHECK_EQUAL(expected, Solution().maxArea(height), height);
    }
    return 0;
}
