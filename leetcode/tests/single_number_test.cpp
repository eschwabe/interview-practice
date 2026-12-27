#include <algorithm>

#include "check.h"

#define main example_main
#include "../single_number.cpp"
#undef main

int main() {
    for(int i = 0; i < 200; ++i) {
        // pairs of distinct values, and one value that has no pair
        int single = RandomInt(-1000, 1000);
        vector<int> input = {single};
        for(int pair = RandomInt(0, 6); pair > 0; --pair) {
            int value = single + pair * 7;
            input.push_back(value);
            input.push_back(value);
        }
        for(size_t j = input.size() - 1; j > 0; --j) {
            swap(input[j], input[RandomInt(0, j)]);
        }
        CHECK_EQUAL(single, Solution().singleNumber(input.data(), input.size()), input);
    }
    return 0;
}
