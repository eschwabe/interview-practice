#include <algorithm>
#include <cstdio>
#include <fstream>
#include <unistd.h>

#include "check.h"

#define main example_main
#include "../printlastlines.cpp"
#undef main

void Check(const string& filename, const string& contents) {
    ofstream(filename) << contents;
    vector<string> lines = SplitLines(contents);
    for(size_t count = 0; count <= lines.size() + 2; ++count) {
        PrintLastLines(filename, count);
        vector<string> expected(lines.end() - min(count, lines.size()), lines.end());
        CHECK_EQUAL(expected, SplitLines(TakeOutput()), contents + " " + to_string(count));
    }
}

int main() {
    char filename[] = "/tmp/printlastlines_test.XXXXXX";
    int file = mkstemp(filename);
    CHECK_EQUAL(true, file != -1, filename);
    close(file);

    Check(filename, "");
    Check(filename, "one\n");
    Check(filename, "one\ntwo\n\nfour\n");
    // the last line has no line break
    Check(filename, "one\ntwo\nthree");

    remove(filename);
    return 0;
}
