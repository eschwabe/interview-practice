#include <set>

#include "check.h"

#define main example_main
#include "../wordsearch.cpp"
#undef main

// Adds the word at every step of every path from a cell. Clears a cell while
// it is on the path.
void AddWords(vector<vector<char>>& board, int row, int col, const string& prefix, set<string>* words) {
    if(row < 0 || row >= static_cast<int>(board.size()) || col < 0 ||
       col >= static_cast<int>(board[row].size()) || board[row][col] == 0) {
        return;
    }
    char letter = board[row][col];
    string word = prefix + letter;
    words->insert(word);
    board[row][col] = 0;
    AddWords(board, row+1, col, word, words);
    AddWords(board, row-1, col, word, words);
    AddWords(board, row, col+1, word, words);
    AddWords(board, row, col-1, word, words);
    board[row][col] = letter;
}

int main() {
    vector<vector<char>> example = { {'A','B','C','E'}, {'S','F','C','S'}, {'A','D','E','E'} };
    CHECK_EQUAL(true, Solution().exist(example, "ABCCED"), "ABCCED");
    CHECK_EQUAL(true, Solution().exist(example, "SEE"), "SEE");
    CHECK_EQUAL(false, Solution().exist(example, "ABCB"), "ABCB");

    vector<vector<vector<char>>> boards = {
        { {'A'} }, { {'A','B','A'} }, { {'A'}, {'B'} }, { {'A','B','A'}, {'B','B','A'} }
    };
    for(auto board : boards) {
        set<string> words;
        for(size_t row = 0; row < board.size(); ++row) {
            for(size_t col = 0; col < board[row].size(); ++col) {
                AddWords(board, row, col, "", &words);
            }
        }
        for(const string& word : AllStrings("AB", 7)) {
            if(!word.empty()) {
                CHECK_EQUAL(words.count(word) > 0, Solution().exist(board, word), word);
            }
        }
    }
    return 0;
}
