/*
  Coursera - Algorithms Part I

  Week 1 - Interview Questions

  Question 4: Union-by-size

  Develop a union-find implementation that uses the same basic strategy as
  weighted quick-union but keeps track of tree height and always links the
  shorter tree to the taller one. Prove a lgN upper bound on the height of the
  trees for N sites with your algorithm.
*/

/*
  Solution:
  Store the height of each tree at its root. Linking a shorter tree below the
  root of a taller one leaves the height unchanged. Only linking two trees of
  equal height makes the result taller, by one.

  Proof of the lg N bound, by showing that a tree of height h has at least 2^h
  sites:
  - A single site has height 0 and 2^0 = 1 site.
  - Linking trees of different heights keeps the taller height h and only adds
    sites, so there are still at least 2^h.
  - Linking two trees of height h gives height h+1, with at least
    2^h + 2^h = 2^(h+1) sites.
  A tree has at most N sites, so 2^h <= N and h <= lg N.
*/

/**
 * Union-find over the integers 0 to N-1, linking by height. Passing a site
 * outside that range throws IndexOutOfBoundsException.
 */
class WeightedQuickUnionHeight {

  private final int[] parent;  // a root is its own parent
  private final int[] height;  // only kept up to date for roots
  private int components;

  /** Start with N components of one site each. */
  public WeightedQuickUnionHeight(int N) {
    parent = new int[N];
    height = new int[N];
    components = N;
    for (int site = 0; site < N; ++site) {
      parent[site] = site;
    }
  }

  /** Number of components. */
  public int count() {
    return components;
  }

  /** Site that identifies the component containing p. */
  public int find(int p) {
    return parent[p] == p ? p : find(parent[p]);
  }

  /** Height of the tree containing p. A single site has height 0. */
  public int height(int p) {
    return height[find(p)];
  }

  /** Whether p and q are in the same component. */
  public boolean connected(int p, int q) {
    return find(p) == find(q);
  }

  /** Merge the components containing p and q. */
  public void union(int p, int q) {
    int a = find(p);
    int b = find(q);
    if (a == b) {
      return;
    }

    if (height[a] < height[b]) {
      parent[a] = b;
    } else {
      parent[b] = a;
      if (height[a] == height[b]) {
        ++height[a];
      }
    }
    --components;
  }
}
