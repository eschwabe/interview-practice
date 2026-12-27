#include <algorithm>
#include <set>

#include "check.h"

#define main example_main
#include "../subsets.cpp"
#undef main

int main() {
    vector<vector<int>> inputs = { {}, {0}, {4,1,0}, {1,2,2}, {2,1,2}, {5,5,5}, {3,1,3,2,1} };
    for(auto input : inputs) {
        set<vector<int>> expected;
        for(int bits = 0; bits < (1 << input.size()); ++bits) {
            vector<int> subset;
            for(size_t i = 0; i < input.size(); ++i) {
                if(bits & (1 << i)) {
                    subset.push_back(input[i]);
                }
            }
            sort(subset.begin(), subset.end());
            expected.insert(subset);
        }
        auto actual = Solution().subsetsWithDup(input);
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(vector<vector<int>>(expected.begin(), expected.end()), actual, input);
    }
    return 0;
}
