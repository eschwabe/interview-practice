#include "check.h"

#define main example_main
#include "../zeromatrix.cpp"
#undef main

int main() {
    for(int i = 0; i < 300; ++i) {
        int rows = RandomInt(1, 5);
        int cols = RandomInt(1, 5);
        vector<vector<int>> input;
        for(int row = 0; row < rows; ++row) {
            input.push_back(RandomInts(cols, 0, 9));
        }

        vector<vector<int>> expected(input);
        for(int row = 0; row < rows; ++row) {
            for(int col = 0; col < cols; ++col) {
                if(input[row][col] == 0) {
                    for(int c = 0; c < cols; ++c) {
                        expected[row][c] = 0;
                    }
                    for(int r = 0; r < rows; ++r) {
                        expected[r][col] = 0;
                    }
                }
            }
        }

        vector<vector<int>> actual(input);
        vector<int*> pointers;
        for(auto& row : actual) {
            pointers.push_back(row.data());
        }
        PropogateZeros(pointers.data(), rows, cols);
        CHECK_EQUAL(expected, actual, input);
    }
    return 0;
}
