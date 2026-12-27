#include <regex>

#include "check.h"

#define main example_main
#include "../validnumbers.cpp"
#undef main

int main() {
    const regex number("\\s*[+-]?([0-9]+\\.?[0-9]*|\\.[0-9]+)([eE][+-]?[0-9]+)?\\s*");
    for(const string& input : AllStrings("1.eE+ ", 6)) {
        CHECK_EQUAL(regex_match(input, number), Solution().isNumber(input.c_str()), input);
    }

    // the solution also accepts hexadecimal
    for(const char* input : {"0x1F", "0Xab", " 0x0 "}) {
        CHECK_EQUAL(true, Solution().isNumber(input), input);
    }
    for(const char* input : {"0x", "0xg", "0x1z", "x1", "abc", "1a", "-", "+"}) {
        CHECK_EQUAL(false, Solution().isNumber(input), input);
    }
    return 0;
}
