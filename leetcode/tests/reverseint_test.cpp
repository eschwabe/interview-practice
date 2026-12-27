#include <algorithm>
#include <climits>

#include "check.h"

#define main example_main
#include "../reverseint.cpp"
#undef main

void Check(int x) {
    string digits = to_string(labs(static_cast<long>(x)));
    std::reverse(digits.begin(), digits.end());
    long long expected = stoll(digits) * (x < 0 ? -1 : 1);
    if(expected > INT_MAX || expected < INT_MIN) {
        expected = 0;
    }
    CHECK_EQUAL(static_cast<int>(expected), Solution().reverse(x), x);
}

int main() {
    CHECK_EQUAL(-321, Solution().reverse(-123), -123);
    CHECK_EQUAL(21, Solution().reverse(120), 120);
    CHECK_EQUAL(0, Solution().reverse(1534236469), 1534236469);

    // the largest results that fit, and the first that don't
    for(int x : {0, INT_MAX, INT_MIN, 1463847412, -1463847412, 1563847412, -1563847412}) {
        Check(x);
    }
    for(int i = 0; i < 2000; ++i) {
        int x = RandomInt(0, INT_MAX - 1) >> RandomInt(0, 30);
        Check(x);
        Check(-x);
    }
    return 0;
}
