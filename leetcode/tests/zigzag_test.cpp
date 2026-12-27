#include "check.h"

#define main example_main
#include "../zigzag.cpp"
#undef main

int main() {
    CHECK_EQUAL(string("PAHNAPLSIIGYIR"), Solution().convert("PAYPALISHIRING", 3), "PAYPALISHIRING");

    const string letters = "ABCDEFGHIJKLMNOPQ";
    for(size_t length = 0; length <= letters.size(); ++length) {
        for(int nrows = 1; nrows <= 7; ++nrows) {
            // write each letter to its row, turning at the top and bottom
            string input = letters.substr(0, length);
            vector<string> rows(nrows);
            int row = 0;
            int step = -1;
            for(char c : input) {
                rows[row].push_back(c);
                if(row == 0 || row == nrows - 1) {
                    step = -step;
                }
                row = nrows == 1 ? 0 : row + step;
            }
            string expected;
            for(const string& r : rows) {
                expected += r;
            }
            CHECK_EQUAL(expected, Solution().convert(input, nrows), input + " " + to_string(nrows));
        }
    }
    return 0;
}
