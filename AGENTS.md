# AGENTS.md

Guidance for coding agents working in this repository.

## Overview

Standalone answers to interview practice problems in C++11, Python 3 and Java. Files don't depend on each other, except in `coursera/algorithms-part1/union-find/`. Tests use no framework beyond Python's `unittest`.

## Commands

```sh
make check              # build and run the C++ programs in src/
make syntax             # compile or parse the C++ files in leetcode/ and all Python files
make test               # run all unit tests
make test-cpp           # build and run the C++ unit tests; add -j to build in parallel
make test-java          # build all Java files and run their unit tests
make test-python        # run the Python unit tests
make src/anagrams       # build one program
```

CI runs `make check`, `make syntax` and `make test`.

## Conventions

- A new C++ program in `src/` needs its own `main` and a line in `PROGS` in the `Makefile`; otherwise it is never built. Add the program to `.gitignore` too.
- Programs in `leetcode/*.cpp` are only syntax-checked by `make syntax`; their unit tests are what builds and runs them.
- Tests go in the `tests/` directory of `leetcode/`, `src/` or `coursera/algorithms-part1/`, never beside the solutions.
- Python files run their example under `if __name__ == '__main__':`, so that the tests can import them, and must work on Python 3.
- C++ tests are one file per solution, `tests/<name>_test.cpp`, found automatically. They include the solution's `.cpp` file with its `main` renamed; `src/tests/check.h` explains how and has the helpers. They run with address and undefined behavior checks, so a memory error fails the test.
- Python tests use `unittest`: `test_leetcode.py` and `test_src.py`. Other files named `test*.py` in the same directories are found automatically.
- Include every standard header a C++ file uses. Older compilers let some through that current ones reject.
- Java tests are plain Java: `UnionFindTest.java`, `AlgorithmsTest.java` (the rest of `coursera/`) and `LeetcodeTest.java`. A new test needs a call in its class's `main`, and a new test class needs a line in the `Makefile`; otherwise it never runs.
- All Java files compile together, so class names must be unique across folders.
- `src/` programs build with `-Wall -Werror`.

## System design

`system-design/` is Markdown only, so `make` and the tests don't cover it.

- Each problem has `prompt.md`, `interviewer.md` and `solution.md`. Keep answers out of `prompt.md`, and out of replies to someone who is practicing.
- Start a new problem from `system-design/templates/problem/` and add it to the table in `system-design/README.md`.
- Name the kind of component before the AWS product, and check AWS limits and availability in the current documentation.
- Draw diagrams in Mermaid. Write problems and solutions fresh rather than copying them from other guides.
- `/mock-interview` is defined in `.claude/skills/mock-interview/`. Never commit anything in `system-design/attempts/`.

## Pitfalls

- A passing `make check` or `make syntax` means the code built and, for `make check`, exited with 0, not that its answer is right. `make test` checks answers, except for `src/philosophers.cpp` and `src/producerconsumer.cpp`, which are threading demos.
- `src/printlastlines` needs a file and a line count; the `Makefile` passes them.
- Don't copy code from Princeton's algs4 library. It is under the GPL, and this repository is MIT.

Changes to `master` go through a pull request.
