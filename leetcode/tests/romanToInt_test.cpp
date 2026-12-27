#include <utility>

#include "check.h"

#define main example_main
#include "../romanToInt.cpp"
#undef main

string ToRoman(int value) {
    const vector<pair<int, string>> symbols = {
        {1000,"M"}, {900,"CM"}, {500,"D"}, {400,"CD"}, {100,"C"}, {90,"XC"},
        {50,"L"}, {40,"XL"}, {10,"X"}, {9,"IX"}, {5,"V"}, {4,"IV"}, {1,"I"}
    };
    string roman;
    for(const auto& symbol : symbols) {
        while(value >= symbol.first) {
            roman += symbol.second;
            value -= symbol.first;
        }
    }
    return roman;
}

int main() {
    CHECK_EQUAL(1994, Solution().romanToInt("MCMXCIV"), "MCMXCIV");
    for(int value = 1; value < 4000; ++value) {
        CHECK_EQUAL(value, Solution().romanToInt(ToRoman(value)), ToRoman(value));
    }
    return 0;
}
