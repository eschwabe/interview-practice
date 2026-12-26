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

Requires `g++` and `make`. The syntax check also needs a JDK and Python 3.

```sh
make            # build the C++ programs in src/
make check      # build them and run each one
make syntax     # compile or parse the LeetCode, Java and Python files
python3 leetcode/edit_distance.py    # run one Python solution
```

`make check` fails if a program doesn't build or exits with an error. It doesn't compare the output with expected answers. `make syntax` skips the Java files in `union-find/`: three need Princeton's [algs4](https://algs4.cs.princeton.edu/code/) library, and `SocialNetworkConnectivity.java` is an incomplete sketch.

## Further reading

- [System Design Primer](https://github.com/donnemartin/system-design-primer)

## License

[MIT](LICENSE), except for `WeightedQuickUnionUF.java` and `WeightedQuickUnionHeight.java` in `coursera/algorithms-part1/union-find/`. Those come from Robert Sedgewick and Kevin Wayne's algs4 library and stay under the GNU GPL, version 3 or later, as their headers say.
