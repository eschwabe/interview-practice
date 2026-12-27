#include <algorithm>

#include "check.h"

#define main example_main
#include "../permutations2.cpp"
#undef main

int main() {
    vector<vector<int>> inputs = { {1}, {1,1}, {1,1,2}, {1,2,3}, {3,3,0,0,2,3,2}, {-1,2,-1,2} };
    for(auto input : inputs) {
        vector<int> numbers(input);
        sort(numbers.begin(), numbers.end());
        vector<vector<int>> expected;
        do {
            expected.push_back(numbers);
        } while(next_permutation(numbers.begin(), numbers.end()));

        auto actual = Solution().permuteUnique(input);
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
