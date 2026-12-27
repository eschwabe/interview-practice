#include <algorithm>

#include "check.h"

#define main example_main
#include "../stablesort.cpp"
#undef main

int main() {
    for(int i = 0; i < 300; ++i) {
        std::vector<int> input = RandomInts(RandomInt(0, 12), -5, 5);
        std::vector<int> expected(input);
        std::sort(expected.begin(), expected.end());
        std::vector<int> actual(input);
        stablesort(actual.data(), actual.size());
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
