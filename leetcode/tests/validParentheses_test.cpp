#include "check.h"

#define main example_main
#include "../validParentheses.cpp"
#undef main

// Removes matching neighbors until none are left
bool Expected(string s) {
    for(size_t i = 0; i + 1 < s.size(); ) {
        string pair = s.substr(i, 2);
        if(pair == "()" || pair == "[]" || pair == "{}") {
            s.erase(i, 2);
            i = 0;
        } else {
            ++i;
        }
    }
    return s.empty();
}

int main() {
    for(const string& input : AllStrings("()[]{}", 6)) {
        CHECK_EQUAL(Expected(input), Solution().isValid(input), input);
    }
    return 0;
}
