#include <climits>

#include "check.h"

#define main example_main
#include "../convert.cpp"
#undef main

void Check(int value) {
    CHECK_EQUAL(to_string(value), IntToString(value), value);
    CHECK_EQUAL(value, StringToInt(to_string(value)), value);
}

int main() {
    for(int value : {0, 1, -1, 10, -10, 100, INT_MAX, INT_MIN}) {
        Check(value);
    }
    for(int i = 0; i < 1000; ++i) {
        int value = RandomInt(0, INT_MAX - 1) >> RandomInt(0, 30);
        Check(value);
        Check(-value);
    }
    return 0;
}
