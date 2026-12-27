#include <algorithm>

#include "check.h"

#define main example_main
#include "../min_stack.cpp"
#undef main

// The solution returns -1 for an empty stack
void CheckStack(MinStack& stack, const vector<int>& expected) {
    CHECK_EQUAL(expected.empty() ? -1 : expected.back(), stack.top(), expected);
    CHECK_EQUAL(expected.empty() ? -1 : *min_element(expected.begin(), expected.end()), stack.getMin(), expected);
}

int main() {
    // use the stack again after emptying it
    MinStack reused;
    reused.push(1);
    reused.pop();
    reused.pop();
    CheckStack(reused, {});
    reused.push(2);
    CheckStack(reused, {2});

    for(int i = 0; i < 100; ++i) {
        MinStack stack;
        vector<int> expected;
        CheckStack(stack, expected);
        for(int step = 0; step < 100; ++step) {
            // grow in some stretches and shrink in others
            if(RandomInt(0, 9) < (step / 20 % 2 ? 3 : 7)) {
                int value = RandomInt(-20, 20);
                stack.push(value);
                expected.push_back(value);
            } else {
                stack.pop();
                if(!expected.empty()) {
                    expected.pop_back();
                }
            }
            CheckStack(stack, expected);
        }
    }
    return 0;
}
