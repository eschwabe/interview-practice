#include <algorithm>

#include "check.h"

#define main example_main
#include "../largest_number.cpp"
#undef main

// Tries every order. All the results have the same length, so the largest
// string is the largest number.
string Expected(vector<int> numbers) {
    string best;
    sort(numbers.begin(), numbers.end());
    do {
        string joined;
        for(int n : numbers) {
            joined += to_string(n);
        }
        best = max(best, joined);
    } while(next_permutation(numbers.begin(), numbers.end()));
    return best[0] == '0' ? "0" : best;
}

void Check(const vector<int>& numbers) {
    vector<int> input(numbers);
    CHECK_EQUAL(Expected(numbers), Solution().largestNumber(input), numbers);
}

int main() {
    vector<int> example = {3, 30, 34, 5, 9};
    CHECK_EQUAL(string("9534330"), Solution().largestNumber(example), example);

    Check({0});
    Check({0, 0, 0});
    Check({121, 12});
    Check({128, 12});
    for(int i = 0; i < 300; ++i) {
        Check(RandomInts(RandomInt(1, 5), 0, i % 2 ? 9 : 999));
    }
    return 0;
}
