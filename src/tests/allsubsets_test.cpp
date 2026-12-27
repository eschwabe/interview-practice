#include <algorithm>
#include <set>

#include "check.h"

#define main example_main
#include "../allsubsets.cpp"
#undef main

int main() {
    for(int n = 0; n <= 6; ++n) {
        set<int> input;
        for(int i = 0; i < n; ++i) {
            input.insert(i * 3);
        }
        // every subset except the empty one
        vector<vector<int>> expected;
        for(int bits = 1; bits < (1 << n); ++bits) {
            vector<int> subset;
            for(int i = 0; i < n; ++i) {
                if(bits & (1 << i)) {
                    subset.push_back(i * 3);
                }
            }
            expected.push_back(subset);
        }
        vector<set<int>> output;
        GetSubsets(input, &output);
        vector<vector<int>> actual;
        for(const auto& subset : output) {
            actual.push_back(vector<int>(subset.begin(), subset.end()));
        }
        sort(expected.begin(), expected.end());
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, n);
    }
    return 0;
}
