#include <set>

#include "check.h"

#define main example_main
#include "../libds_btree.cpp"
#undef main

void CheckTree(BinaryTree& tree, const std::multiset<int>& expected) {
    std::vector<int> values(expected.begin(), expected.end());
    TakeOutput();
    tree.Print(std::cout);
    std::istringstream printed(TakeOutput());
    std::vector<int> actual;
    int value;
    while(printed >> value) {
        actual.push_back(value);
    }
    CHECK_EQUAL(values, actual, values);
    for(int i = -1; i <= 10; ++i) {
        CHECK_EQUAL(expected.count(i) > 0, tree.Find(i), values);
    }
}

int main() {
    for(int i = 0; i < 100; ++i) {
        BinaryTree tree;
        std::multiset<int> expected;
        CheckTree(tree, expected);
        for(int step = 0; step < 60; ++step) {
            int value = RandomInt(0, 9);
            if(RandomInt(0, 1)) {
                tree.Insert(value);
                expected.insert(value);
            } else {
                auto found = expected.find(value);
                CHECK_EQUAL(found != expected.end(), tree.Remove(value), value);
                if(found != expected.end()) {
                    expected.erase(found);
                }
            }
            CheckTree(tree, expected);
        }
    }
    return 0;
}
