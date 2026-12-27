#include "check.h"

#define main example_main
#include "../multiply_strings.cpp"
#undef main

int main() {
    CHECK_EQUAL(string("0"), Solution().multiply("0", "9133"), "0 * 9133");
    CHECK_EQUAL(string("0"), Solution().multiply("9133", "0"), "9133 * 0");

    for(int i = 0; i < 1000; ++i) {
        // vary the number of digits
        long long a = RandomInt(0, 1 << RandomInt(1, 30));
        long long b = RandomInt(0, 1 << RandomInt(1, 30));
        CHECK_EQUAL(to_string(a * b), Solution().multiply(to_string(a), to_string(b)),
                    to_string(a) + " * " + to_string(b));
    }

    // too large for any integer type: (10^n - 1)^2 is n-1 nines, 8, n-1 zeros, 1
    const int n = 50;
    string nines(n, '9');
    CHECK_EQUAL(string(n-1, '9') + "8" + string(n-1, '0') + "1", Solution().multiply(nines, nines), nines);
    return 0;
}
