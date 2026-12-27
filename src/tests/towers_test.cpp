#include "check.h"

#define main example_main
#include "../towers.cpp"
#undef main

int main() {
    for(int count = 1; count <= 6; ++count) {
        s_source = s_dest = s_temp = MyStack();
        for(int disc = count; disc > 0; --disc) {
            s_source.push(disc);
        }
        const auto discs = s_source.get_container();
        TakeOutput();
        MoveDisc(s_source, s_dest, s_temp, count);

        CHECK_EQUAL(true, s_source.empty() && s_temp.empty() && s_dest.get_container() == discs, count);

        // the solution prints the three stacks after each move
        int moves = 0;
        for(const string& line : SplitLines(TakeOutput())) {
            moves += line.find("SRC:") == 0;
            istringstream stack(line);
            string name;
            stack >> name;
            int below = count + 1;
            int disc;
            while(stack >> disc) {
                CHECK_EQUAL(true, disc < below, line);
                below = disc;
            }
        }
        CHECK_EQUAL((1 << count) - 1, moves, count);
    }
    return 0;
}
