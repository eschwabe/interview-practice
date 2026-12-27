#include <algorithm>

#include "check.h"

#define main example_main
#include "../parenthesization.cpp"
#undef main

bool Balanced(const string& s) {
    int depth = 0;
    for(char c : s) {
        depth += c == '(' ? 1 : -1;
        if(depth < 0) {
            return false;
        }
    }
    return depth == 0;
}

int main() {
    for(size_t count = 0; count <= 5; ++count) {
        vector<string> expected;
        for(const string& s : AllStrings("()", 2 * count)) {
            if(s.size() == 2 * count && Balanced(s)) {
                expected.push_back(s);
            }
        }
        vector<string> actual;
        BuildString("", count, count, &actual);
        sort(expected.begin(), expected.end());
        sort(actual.begin(), actual.end());
        CHECK_EQUAL(expected, actual, count);
    }
    return 0;
}
