#include <algorithm>
#include <climits>

#include "check.h"

#define main example_main
#include "../dungeon.cpp"
#undef main

// Tries every path, and returns the lowest health total along the best one
int BestLow(const vector<vector<int>>& dungeon, size_t row, size_t col, int total, int low) {
    if(row == dungeon.size() || col == dungeon[row].size()) {
        return INT_MIN;
    }
    total += dungeon[row][col];
    low = min(low, total);
    if(row + 1 == dungeon.size() && col + 1 == dungeon[row].size()) {
        return low;
    }
    return max(BestLow(dungeon, row+1, col, total, low), BestLow(dungeon, row, col+1, total, low));
}

int main() {
    vector<vector<int>> example = { {-2,-3,3}, {-5,-10,1}, {10,30,-5} };
    CHECK_EQUAL(7, Solution().calculateMinimumHP(example), example);

    for(int i = 0; i < 500; ++i) {
        vector<vector<int>> dungeon;
        int rows = RandomInt(1, 4);
        int cols = RandomInt(1, 4);
        for(int row = 0; row < rows; ++row) {
            dungeon.push_back(RandomInts(cols, -9, 9));
        }
        CHECK_EQUAL(1 - BestLow(dungeon, 0, 0, 0, 0), Solution().calculateMinimumHP(dungeon), dungeon);
    }
    return 0;
}
