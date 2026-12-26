# Interview practice

Solutions to interview practice problems in C++, Python and Java, from LeetCode, *Cracking the Coding Interview*, *Programming Interviews Exposed* and Coursera's Algorithms, Part I. Kept for reference.

These are practice answers, not a library. Some favor a clear approach over the fastest one.

## Layout

| Path | Contents |
| --- | --- |
| `src/` | Book problems, data structures and C++11 threading examples |
| `leetcode/` | LeetCode solutions, one file per problem |
| `coursera/algorithms-part1/` | Job interview questions from the Princeton course |

## Run

Requires `g++` and `make`. The syntax check also needs a JDK and Python 3, and the unit tests need a JDK.

```sh
make            # build the C++ programs in src/
make check      # build them and run each one
make syntax     # compile or parse the LeetCode, Java and Python files
make test       # run the unit tests for the Java union-find classes
python3 leetcode/edit_distance.py    # run one Python solution
```

`make check` fails if a program doesn't build or exits with an error. It doesn't compare the output with expected answers. `make syntax` skips the Java files in `union-find/`. `make test` covers the two union-find classes there, but `SuccessorWithDelete.java` and `SocialNetworkConnectivity.java` (an incomplete sketch) aren't built.

## Further reading

- [System Design Primer](https://github.com/donnemartin/system-design-primer)

## License

[MIT](LICENSE)
