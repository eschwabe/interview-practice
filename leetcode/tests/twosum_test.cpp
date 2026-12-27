#include "check.h"

#define main example_main
#include "../twosum.cpp"
#undef main

int main() {
    // positions count from 1
    vector<int> example = {2,7,11,15};
    CHECK_EQUAL(vector<int>({1,2}), Solution().twoSum(example, 9), example);
    vector<int> same = {3,3};
    CHECK_EQUAL(vector<int>({1,2}), Solution().twoSum(same, 6), same);

    for(int i = 0; i < 500; ++i) {
        vector<int> input = RandomInts(RandomInt(0, 6), -6, 6);
        int target = RandomInt(-12, 12);
        bool possible = false;
        for(size_t a = 0; a < input.size(); ++a) {
            for(size_t b = a + 1; b < input.size(); ++b) {
                possible = possible || input[a] + input[b] == target;
            }
        }
        // several pairs can be right, so check the pair instead of comparing it
        vector<int> actual = Solution().twoSum(input, target);
        CHECK_EQUAL(possible ? size_t(2) : size_t(0), actual.size(), input);
        if(possible) {
            CHECK_EQUAL(true, 1 <= actual[0] && actual[0] < actual[1] && actual[1] <= static_cast<int>(input.size()), input);
            CHECK_EQUAL(target, input[actual[0]-1] + input[actual[1]-1], input);
        }
    }
    return 0;
}
