#include <algorithm>
#include <set>

#include "check.h"

#define main example_main
#include "../threesum.cpp"
#undef main

int main() {
    for(int i = 0; i < 500; ++i) {
        vector<int> input = RandomInts(RandomInt(0, 10), -5, 5);
        set<vector<int>> expected;
        for(size_t a = 0; a < input.size(); ++a) {
            for(size_t b = a + 1; b < input.size(); ++b) {
                for(size_t c = b + 1; c < input.size(); ++c) {
                    if(input[a] + input[b] + input[c] == 0) {
                        vector<int> triple = {input[a], input[b], input[c]};
                        sort(triple.begin(), triple.end());
                        expected.insert(triple);
                    }
                }
            }
        }
        vector<int> numbers(input);
        auto actual = Solution().threeSum(numbers);
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(vector<vector<int>>(expected.begin(), expected.end()), actual, input);
    }
    return 0;
}
