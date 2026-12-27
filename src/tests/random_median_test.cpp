#include <algorithm>

#include "check.h"

#define main example_main
#include "../random_median.cpp"
#undef main

int main() {
    CHECK_EQUAL(0.0, GetMedian(), "no numbers");
    for(int i = 0; i < 200; ++i) {
        // the solution keeps its numbers in globals
        low = decltype(low)();
        high = decltype(high)();
        vector<int> numbers;
        for(int count = 0; count < 20; ++count) {
            int number = RandomInt(-15, 15);
            AddNumber(number);
            numbers.push_back(number);
            sort(numbers.begin(), numbers.end());
            size_t size = numbers.size();
            CHECK_EQUAL((numbers[(size-1) / 2] + numbers[size / 2]) / 2.0, GetMedian(), numbers);
        }
    }
    return 0;
}
