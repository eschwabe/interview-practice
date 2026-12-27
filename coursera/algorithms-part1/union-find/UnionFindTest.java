import java.util.Random;

/**
 * Unit tests for WeightedQuickUnionUF and WeightedQuickUnionHeight. Run them
 * with `make test`. They use no test framework; a failed check throws, so the
 * program exits with an error.
 */
class UnionFindTest {

  private static void check(boolean condition, String message) {
    if (!condition) {
      throw new AssertionError(message);
    }
  }

  private static void checkEquals(int expected, int actual, String message) {
    check(expected == actual, message + ": expected " + expected + ", got " + actual);
  }

  private static void checkOutOfRange(Runnable action, String message) {
    try {
      action.run();
    } catch (IndexOutOfBoundsException e) {
      return;
    }
    throw new AssertionError(message + ": expected IndexOutOfBoundsException");
  }

  static void testSizeStartsSeparate() {
    WeightedQuickUnionUF uf = new WeightedQuickUnionUF(4);
    checkEquals(4, uf.count(), "count");
    for (int i = 0; i < 4; ++i) {
      checkEquals(i, uf.findMax(i), "findMax(" + i + ")");
    }
    check(!uf.connected(0, 3), "0 and 3 start separate");
  }

  // the example in the question
  static void testSizeFindsLargest() {
    WeightedQuickUnionUF uf = new WeightedQuickUnionUF(10);
    uf.union(9, 1);
    uf.union(2, 6);
    uf.union(1, 2);
    for (int i : new int[] {1, 2, 6, 9}) {
      checkEquals(9, uf.findMax(i), "findMax(" + i + ")");
    }
    checkEquals(8, uf.findMax(8), "findMax(8)");
    checkEquals(7, uf.count(), "count");
  }

  // the largest element joins from the smaller tree, so it is not the root
  static void testSizeLargestIsNotRoot() {
    WeightedQuickUnionUF uf = new WeightedQuickUnionUF(5);
    uf.union(0, 1);
    uf.union(0, 2);
    uf.union(4, 0);
    check(uf.find(0) != 4, "4 is not the root");
    for (int i : new int[] {0, 1, 2, 4}) {
      checkEquals(4, uf.findMax(i), "findMax(" + i + ")");
    }
  }

  static void testSizeRepeatedUnion() {
    WeightedQuickUnionUF uf = new WeightedQuickUnionUF(3);
    uf.union(0, 1);
    uf.union(1, 0);
    uf.union(2, 2);
    checkEquals(2, uf.count(), "count");
    check(!uf.connected(1, 2), "1 and 2 stay separate");
  }

  static void testSizeOutOfRange() {
    WeightedQuickUnionUF uf = new WeightedQuickUnionUF(3);
    checkOutOfRange(() -> uf.find(-1), "find(-1)");
    checkOutOfRange(() -> uf.findMax(3), "findMax(3)");
    checkOutOfRange(() -> uf.union(0, 3), "union(0, 3)");
    checkEquals(3, uf.count(), "count after a rejected union");
  }

  static void testHeightTracksTaller() {
    WeightedQuickUnionHeight uf = new WeightedQuickUnionHeight(5);
    checkEquals(0, uf.height(0), "single site");
    uf.union(0, 1);
    checkEquals(1, uf.height(1), "two single sites");
    uf.union(2, 0);
    checkEquals(1, uf.height(2), "shorter tree linked to a taller one");
    uf.union(3, 4);
    uf.union(4, 1);
    checkEquals(2, uf.height(3), "two trees of height 1");
    checkEquals(1, uf.count(), "count");
  }

  static void testHeightRepeatedUnion() {
    WeightedQuickUnionHeight uf = new WeightedQuickUnionHeight(3);
    uf.union(0, 1);
    uf.union(1, 0);
    checkEquals(1, uf.height(0), "height");
    checkEquals(2, uf.count(), "count");
    check(!uf.connected(1, 2), "1 and 2 stay separate");
  }

  static void testHeightOutOfRange() {
    WeightedQuickUnionHeight uf = new WeightedQuickUnionHeight(3);
    checkOutOfRange(() -> uf.find(-1), "find(-1)");
    checkOutOfRange(() -> uf.union(0, 3), "union(0, 3)");
    checkEquals(3, uf.count(), "count after a rejected union");
  }

  // pairing up equal trees gives the tallest tree possible for N sites
  static void testHeightReachesBound() {
    int N = 1024;
    WeightedQuickUnionHeight uf = new WeightedQuickUnionHeight(N);
    for (int step = 1; step < N; step *= 2) {
      for (int i = 0; i < N; i += 2 * step) {
        uf.union(i, i + step);
      }
    }
    checkEquals(1, uf.count(), "count");
    checkEquals(10, uf.height(0), "height for 1024 sites");
  }

  // compare both classes with a simple model that labels every element
  static void testRandomUnions() {
    int N = 60;
    Random random = new Random(1);
    for (int round = 0; round < 50; ++round) {
      WeightedQuickUnionUF bySize = new WeightedQuickUnionUF(N);
      WeightedQuickUnionHeight byHeight = new WeightedQuickUnionHeight(N);
      int[] label = new int[N];
      for (int i = 0; i < N; ++i) {
        label[i] = i;
      }

      int unions = random.nextInt(N);
      for (int u = 0; u < unions; ++u) {
        int p = random.nextInt(N);
        int q = random.nextInt(N);
        bySize.union(p, q);
        byHeight.union(p, q);
        int from = label[p];
        int to = label[q];
        for (int i = 0; i < N; ++i) {
          if (label[i] == from) {
            label[i] = to;
          }
        }
      }

      int components = 0;
      for (int p = 0; p < N; ++p) {
        int max = p;
        int size = 0;
        for (int q = 0; q < N; ++q) {
          boolean same = label[p] == label[q];
          check(same == bySize.connected(p, q), "by size: connected(" + p + ", " + q + ")");
          check(same == byHeight.connected(p, q), "by height: connected(" + p + ", " + q + ")");
          if (same) {
            max = Math.max(max, q);
            ++size;
          }
        }
        if (max == p) {
          ++components;
        }
        checkEquals(max, bySize.findMax(p), "findMax(" + p + ")");
        check(1 << byHeight.height(p) <= size, "height of " + p + " is within lg of its size");
      }
      checkEquals(components, bySize.count(), "by size: count");
      checkEquals(components, byHeight.count(), "by height: count");
    }
  }

  public static void main(String[] args) {
    testSizeStartsSeparate();
    testSizeFindsLargest();
    testSizeLargestIsNotRoot();
    testSizeRepeatedUnion();
    testSizeOutOfRange();
    testHeightTracksTaller();
    testHeightRepeatedUnion();
    testHeightOutOfRange();
    testHeightReachesBound();
    testRandomUnions();
    System.out.println("All 10 union-find tests passed");
  }
}
