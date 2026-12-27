#include <algorithm>

#include "check.h"

#define main example_main
#include "../remove_array_duplicates.cpp"
#undef main

int main() {
    for(int i = 0; i < 300; ++i) {
        vector<int> input = RandomInts(RandomInt(0, 10), -3, 3);
        sort(input.begin(), input.end());
        vector<int> expected(input);
        expected.erase(unique(expected.begin(), expected.end()), expected.end());

        vector<int> actual(input);
        actual.resize(Solution().removeDuplicates(actual.data(), actual.size()));
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
