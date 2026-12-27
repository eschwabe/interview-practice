import java.util.Random;
import java.util.TreeSet;

/**
 * Unit tests for the classes in this directory. Run them with `make test`. They use no test framework; a failed check throws, so the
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

  // 4, 5 and 6 are removed before and after each other, so groups join both ways
  static void testSuccessorSkipsRemoved() {
    SuccessorWithDelete set = new SuccessorWithDelete(10);
    checkEquals(4, set.successor(4), "nothing removed");
    for (int x : new int[] {1, 2, 3, 5, 6, 4}) {
      set.remove(x);
    }
    checkEquals(0, set.successor(0), "successor(0)");
    for (int x = 1; x <= 7; ++x) {
      checkEquals(7, set.successor(x), "successor(" + x + ")");
    }
    checkEquals(8, set.successor(8), "successor(8)");
  }

  // the last integer has no successor, so it can't be removed
  static void testSuccessorLastInteger() {
    SuccessorWithDelete set = new SuccessorWithDelete(3);
    checkOutOfRange(() -> set.remove(2), "remove(2)");
    checkEquals(2, set.successor(2), "successor(2)");
  }

  // compare with a sorted set
  static void testSuccessorRandomRemovals() {
    int N = 60;
    Random random = new Random(1);
    for (int round = 0; round < 50; ++round) {
      SuccessorWithDelete set = new SuccessorWithDelete(N);
      TreeSet<Integer> expected = new TreeSet<Integer>();
      for (int i = 0; i < N; ++i) {
        expected.add(i);
      }
      for (int r = 0; r < N; ++r) {
        int removed = random.nextInt(N - 1);
        set.remove(removed);
        expected.remove(removed);
        for (int x = 0; x < N; ++x) {
          checkEquals(expected.ceiling(x), set.successor(x), "successor(" + x + ")");
        }
      }
    }
  }

  // takes milliseconds in logarithmic time, but far over the limit in linear time
  static void testSuccessorIsFast() {
    int N = 200000;
    long limit = 5000000000L;
    long start = System.nanoTime();
    SuccessorWithDelete set = new SuccessorWithDelete(N);
    for (int x = 0; x < N - 1; ++x) {
      set.remove(x);
      checkEquals(x + 1, set.successor(0), "successor(0)");
      check(System.nanoTime() - start < limit, "too slow: over 5 seconds at " + x + " removals");
    }
  }

  static void testSocialNetwork() {
    SocialNetworkConnectivity network = new SocialNetworkConnectivity(4);
    check(!network.fullyConnected(), "no friendships");
    network.addFriendship(0, 1);
    network.addFriendship(2, 3);
    network.addFriendship(1, 0);
    check(!network.fullyConnected(), "two separate pairs, one repeated");
    network.addFriendship(3, 0);
    check(network.fullyConnected(), "pairs joined");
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
    testSuccessorSkipsRemoved();
    testSuccessorLastInteger();
    testSuccessorRandomRemovals();
    testSuccessorIsFast();
    testSocialNetwork();
    System.out.println("All 15 union-find tests passed");
  }
}
