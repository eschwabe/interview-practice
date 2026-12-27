#include "check.h"

#define main example_main
#include "../reversewords.cpp"
#undef main

int main() {
    CHECK_EQUAL(string("stuff! do sort"), ReverseWords("sort do stuff!"), "sort do stuff!");

    // unlike leetcode/reverse_words.cpp, this keeps every space
    for(const string& input : AllStrings("ab ", 7)) {
        string expected;
        for(size_t start = 0; start < input.size(); ) {
            size_t end = start + 1;
            while(end < input.size() && input[start] != ' ' && input[end] != ' ') {
                ++end;
            }
            expected = input.substr(start, end - start) + expected;
            start = end;
        }
        CHECK_EQUAL(expected, ReverseWords(input), input);
    }
    return 0;
}
