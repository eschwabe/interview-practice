# Interview practice

Solutions to interview practice problems in C++, Python and Java, from LeetCode, *Cracking the Coding Interview*, *Programming Interviews Exposed* and Coursera's Algorithms, Part I. Kept for reference.

These are practice answers, not a library. Some favor a clear approach over the fastest one.

## Layout

| Path | Contents |
| --- | --- |
| `src/` | Book problems, data structures and C++11 threading examples |
| `leetcode/` | LeetCode solutions, one file per problem |
| `coursera/algorithms-part1/` | Job interview questions from the Princeton course |
| [`system-design/`](system-design/README.md) | System design practice problems and guides, using AWS |

Unit tests for the code are in a `tests/` directory inside each of the first three.

## Run

Requires `g++` and `make`. The syntax check also needs Python 3, and the unit tests need Python 3.8 or later, a JDK, and a compiler with address and undefined behavior sanitizers, such as GCC or Clang.

```sh
make            # build the C++ programs in src/
make check      # build them and run each one
make syntax     # compile or parse the LeetCode C++ files and the Python files
make test       # run the unit tests
python3 leetcode/edit_distance.py    # run one Python solution
```

`make check` fails if a program doesn't build or exits with an error. It doesn't compare the output with expected answers. `make test` does, for everything except the two threading programs, `src/philosophers.cpp` and `src/producerconsumer.cpp`.

## License

[MIT](LICENSE)
