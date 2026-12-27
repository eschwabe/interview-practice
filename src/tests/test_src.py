"""Unit tests for the Python files in src/. Run them with `make test-python`."""

import collections
import itertools
import math
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..'))

import generate_products
import generate_sets
import hanoi
import sort_anagrams


class GenerateProductsTest(unittest.TestCase):
    def test_every_non_empty_subset(self):
        for numbers in ([], [5], [2, 3, 7], [2, 11, 3, 4, 7, 8]):
            expected = [math.prod(c) for n in range(1, len(numbers) + 1)
                        for c in itertools.combinations(numbers, n)]
            self.assertEqual(sorted(expected), sorted(generate_products.all_products(numbers)))


class GenerateSetsTest(unittest.TestCase):
    def test_every_subset(self):
        for n in range(6):
            expected = {frozenset(c) for size in range(n + 1)
                        for c in itertools.combinations(range(n), size)}
            actual = generate_sets.generate_sets(set(range(n)))
            self.assertEqual(2 ** n, len(actual))
            self.assertEqual(expected, set(map(frozenset, actual)))


class Peg(list):
    """A peg that rejects a disk placed on a smaller one, and counts the moves."""
    moves = 0

    def append(self, disk):
        if self and self[-1] < disk:
            raise AssertionError('disk %d placed on %d' % (disk, self[-1]))
        Peg.moves += 1
        super().append(disk)


class HanoiTest(unittest.TestCase):
    def test_moves_all_disks(self):
        for n in range(7):
            disks = list(range(n, 0, -1))
            src, dest, tmp = Peg(disks), Peg(), Peg()
            Peg.moves = 0
            hanoi.move_disks(src, dest, tmp, n)
            self.assertEqual(([], disks, []), (src, dest, tmp))
            self.assertEqual(2 ** n - 1, Peg.moves)


class SortAnagramsTest(unittest.TestCase):
    def test_anagrams_are_adjacent(self):
        words = ['god', 'asdf', 'dog', 'asfd', 'asdflkjf', 'more', 'fas', 'god']
        actual = sort_anagrams.sort_anagrams(words)
        self.assertEqual(collections.Counter(words), collections.Counter(actual))
        groups = [key for key, _ in itertools.groupby(actual, key=sorted)]
        self.assertEqual(len(set(map(tuple, groups))), len(groups))

    def test_empty(self):
        self.assertEqual([], sort_anagrams.sort_anagrams([]))


if __name__ == '__main__':
    unittest.main(buffer=True)
