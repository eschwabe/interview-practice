#include <algorithm>

#include "check.h"

#define main example_main
#include "../stringcombinations.cpp"
#undef main

int main() {
    for(const string& input : {"", "a", "1234", "abcdef"}) {
        vector<string> expected;
        for(int bits = 1; bits < (1 << input.size()); ++bits) {
            string combination;
            for(size_t i = 0; i < input.size(); ++i) {
                if(bits & (1 << i)) {
                    combination.push_back(input[i]);
                }
            }
            expected.push_back(combination);
        }
        print_string_combinations(input);
        vector<string> actual = SplitLines(TakeOutput());
        sort(expected.begin(), expected.end());
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
