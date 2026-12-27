/*
  Coursera - Algorithms Part I

  Week 1 - Interview Questions

  Question 2: Union-find with specific canonical element.

  Add a method to the union-find data type that returns the largest element in
  the connected component containing i. All operations should take logarithmic
  time or better. For example, if one of the components is {1,2,6,9}, the
  method should return 9 for each of its four elements.
*/

/*
  Solution:
  Keep each component as a tree and link the root of the smaller tree to the
  root of the larger one. An element only gets one level deeper when its
  component at least doubles in size, which can happen at most lg N times, so
  no tree is taller than lg N.

  The root is not always the largest element, so store the largest element of
  each component at its root and combine the two values on every union.
*/

/**
 * Union-find over the integers 0 to N-1, linking by size. Passing an element
 * outside that range throws IndexOutOfBoundsException.
 */
class WeightedQuickUnionUF {

  // For a root, the size of its tree, negated. Otherwise, the parent element.
  private final int[] node;

  // For a root, the largest element in its tree. Out of date for other elements.
  private final int[] largest;

  private int components;

  /** Start with N components of one element each. */
  public WeightedQuickUnionUF(int N) {
    node = new int[N];
    largest = new int[N];
    components = N;
    for (int i = 0; i < N; ++i) {
      node[i] = -1;
      largest[i] = i;
    }
  }

  /** Number of components. */
  public int count() {
    return components;
  }

  /** Element that identifies the component containing p. */
  public int find(int p) {
    int current = p;
    while (node[current] >= 0) {
      current = node[current];
    }
    return current;
  }

  /** Largest element in the component containing p. */
  public int findMax(int p) {
    return largest[find(p)];
  }

  /** Whether p and q are in the same component. */
  public boolean connected(int p, int q) {
    return find(p) == find(q);
  }

  /** Merge the components containing p and q. */
  public void union(int p, int q) {
    int big = find(p);
    int small = find(q);
    if (big == small) {
      return;
    }

    // sizes are negated, so the larger value is the smaller tree
    if (node[big] > node[small]) {
      int swap = big;
      big = small;
      small = swap;
    }

    node[big] += node[small];
    node[small] = big;
    largest[big] = Math.max(largest[big], largest[small]);
    --components;
  }
}
