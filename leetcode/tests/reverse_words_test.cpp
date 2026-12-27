#include "check.h"

#define main example_main
#include "../reverse_words.cpp"
#undef main

int main() {
    string example = "  the   sky is blue ";
    Solution().reverseWords(example);
    CHECK_EQUAL(string("blue is sky the"), example, "the example");

    for(const string& input : AllStrings("ab ", 7)) {
        string expected;
        string word;
        istringstream stream(input);
        while(stream >> word) {
            expected = expected.empty() ? word : word + " " + expected;
        }
        string actual(input);
        Solution().reverseWords(actual);
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
