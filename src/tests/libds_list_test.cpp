#include <deque>

#include "check.h"

#define main example_main
#include "../libds_list.cpp"
#undef main

int main() {
    // removing the last element from one end leaves nothing at the other
    List single;
    single.AppendTail(5);
    CHECK_EQUAL(5, single.RemoveHead(), "one element");
    CHECK_EQUAL(-1, single.RemoveTail(), "an empty list");

    for(int i = 0; i < 200; ++i) {
        List list;
        std::deque<int> expected;
        for(int step = 0; step < 60; ++step) {
            int value = RandomInt(0, 99);
            int front = expected.empty() ? -1 : expected.front();
            int back = expected.empty() ? -1 : expected.back();
            switch(RandomInt(0, 3)) {
            case 0:
                list.AppendHead(value);
                expected.push_front(value);
                break;
            case 1:
                list.AppendTail(value);
                expected.push_back(value);
                break;
            case 2:
                CHECK_EQUAL(front, list.RemoveHead(), "RemoveHead");
                if(!expected.empty()) {
                    expected.pop_front();
                }
                break;
            case 3:
                CHECK_EQUAL(back, list.RemoveTail(), "RemoveTail");
                if(!expected.empty()) {
                    expected.pop_back();
                }
                break;
            }
        }
    }
    return 0;
}
