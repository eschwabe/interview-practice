#include "check.h"

#define main example_main
#include "../removechars.cpp"
#undef main

int main() {
    CHECK_EQUAL(string("My Lttl Pny"), remove_chars("My Little Pony", "aeiou"), "My Little Pony");
    CHECK_EQUAL(string("abc"), remove_chars("abc", ""), "nothing to remove");
    CHECK_EQUAL(string(""), remove_chars("", "abc"), "an empty string");
    CHECK_EQUAL(string(""), remove_chars("aabbaa", "ba"), "aabbaa");
    CHECK_EQUAL(string("A"), remove_chars("Aa", "a"), "Aa");
    return 0;
}
