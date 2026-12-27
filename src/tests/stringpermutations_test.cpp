#include <algorithm>

#include "check.h"

#define main example_main
#include "../stringpermutations.cpp"
#undef main

int main() {
    for(const string& input : {"a", "ab", "hat", "tire", "sweat"}) {
        string letters(input);
        sort(letters.begin(), letters.end());
        vector<string> expected;
        do {
            expected.push_back(letters);
        } while(next_permutation(letters.begin(), letters.end()));

        perm(input, 0);
        vector<string> actual = SplitLines(TakeOutput());
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, input);

        actual = GenerateStrings(input, "");
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
