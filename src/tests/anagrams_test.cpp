#include <algorithm>
#include <set>

#include "check.h"

#define main example_main
#include "../anagrams.cpp"
#undef main

string Key(string s) {
    sort(s.begin(), s.end());
    return s;
}

int main() {
    vector<vector<string>> inputs = {
        {}, {"a"}, {"dog", "something", "god", "licker", "dice", "kicler", "cide"},
        {"ab", "aab", "ba", "abb", "aba", "ab"}
    };
    for(const auto& input : inputs) {
        vector<string> list(input);
        SortAnagramList(&list);

        // each group of anagrams is in one place
        set<string> seen;
        for(size_t i = 0; i < list.size(); ++i) {
            if(i == 0 || Key(list[i]) != Key(list[i-1])) {
                CHECK_EQUAL(true, seen.insert(Key(list[i])).second, list);
            }
        }
        // no word was lost or added
        vector<string> expected(input);
        sort(expected.begin(), expected.end());
        sort(list.begin(), list.end());
        CHECK_EQUAL(expected, list, input);
    }
    return 0;
}
