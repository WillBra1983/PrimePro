#ifndef PPF_SEGMENTED_SIEVE_H
#define PPF_SEGMENTED_SIEVE_H

#include <algorithm>
#include <cmath>
#include <cstdint>
#include <vector>

namespace ppf {
// Exact odd-only sieve. Memory depends on sqrt(limit) and one segment,
// not the number of primes emitted. The visitor receives primes in order.
template<class Visitor>
void visit_interval_primes(std::int64_t lower, std::int64_t limit, Visitor&& visit) {
    if (lower > limit || limit < 2) return;
    if (lower <= 2) visit(std::int64_t{2});
    const auto first_odd = std::max<std::int64_t>(3, lower) | 1;
    if (first_odd > limit) return;
    auto root = static_cast<std::int64_t>(std::sqrt(static_cast<double>(limit)));
    while (root + 1 <= limit / (root + 1)) ++root;
    while (root > limit / root) --root;
    std::vector<bool> small(static_cast<std::size_t>(root + 1));
    std::vector<int> bases;
    for (std::int64_t p = 3; p <= root; p += 2) {
        if (small[p]) continue;
        bases.push_back(static_cast<int>(p));
        if (p <= root / p) {
            for (auto j = p * p; j <= root; j += 2 * p) small[j] = true;
        }
    }

    constexpr std::int64_t block_odds = 1 << 19;
    std::vector<unsigned char> composite(static_cast<std::size_t>(
        std::min(block_odds, (limit - first_odd) / 2 + 1)));
    for (std::int64_t low = first_odd; low <= limit; low += 2 * block_odds) {
        const auto high = std::min(limit, low + 2 * (block_odds - 1));
        const auto count = (high - low) / 2 + 1;
        std::fill_n(composite.begin(), count, 0);
        for (std::int64_t p : bases) {
            if (p * p > high) break;
            auto first = std::max(p * p, ((low + p - 1) / p) * p);
            if (first % 2 == 0) first += p;
            for (auto index = (first - low) / 2; index < count; index += p)
                composite[index] = 1;
        }
        for (std::int64_t i = 0; i < count; ++i)
            if (!composite[i]) visit(low + i * 2);
    }
}

template<class Visitor>
void visit_interval_primes(std::int64_t limit, Visitor&& visit) {
    visit_interval_primes(2, limit, visit);
}
}
#endif
