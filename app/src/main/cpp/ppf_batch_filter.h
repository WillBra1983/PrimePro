#pragma once
#include <gmpxx.h>
#include <algorithm>
#include <vector>

// Exact divisibility filter. Leaves remain in the original order; if a
// subtree product is coprime to the primorial, every leaf is coprime to it.
namespace ppf_batch {
struct Node {
    mpz_class product;
    size_t begin, end;
    int left = -1, right = -1;
};

inline int tree(std::vector<Node>& nodes, const std::vector<mpz_class>& candidates,
                const std::vector<size_t>& indices, size_t begin, size_t end) {
    int id = static_cast<int>(nodes.size());
    nodes.push_back(Node{mpz_class(1), begin, end});
    if (end - begin == 1) nodes[id].product = candidates[indices[begin]];
    else {
        size_t mid = begin + (end - begin) / 2;
        int l = tree(nodes, candidates, indices, begin, mid);
        int r = tree(nodes, candidates, indices, mid, end);
        nodes[id].left = l;
        nodes[id].right = r;
        nodes[id].product = nodes[l].product * nodes[r].product;
    }
    return id;
}

inline void select(const std::vector<Node>& nodes, int id, const mpz_class& inherited,
                   const std::vector<size_t>& indices, std::vector<size_t>& survivors) {
    const auto& n = nodes[id];
    mpz_class divisor;
    mpz_gcd(divisor.get_mpz_t(), n.product.get_mpz_t(), inherited.get_mpz_t());
    if (divisor == 1) {
        survivors.insert(survivors.end(), indices.begin() + n.begin, indices.begin() + n.end);
    } else if (n.left != -1) {
        select(nodes, n.left, divisor, indices, survivors);
        select(nodes, n.right, divisor, indices, survivors);
    }
}

inline std::vector<size_t> filter(const std::vector<mpz_class>& candidates,
                                  const std::vector<size_t>& input, const mpz_class& product) {
    std::vector<size_t> survivors;
    for (size_t begin = 0; begin < input.size(); begin += 16) {
        std::vector<Node> nodes;
        nodes.reserve(31);
        int root = tree(nodes, candidates, input, begin, std::min(begin + 16, input.size()));
        select(nodes, root, product, input, survivors);
    }
    return survivors;
}
}
