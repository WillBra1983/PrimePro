#pragma once

#include <gmpxx.h>
#include <algorithm>
#include <cstddef>
#include <limits>
#include <numeric>
#include <stdexcept>
#include <vector>

namespace ppf_search {
// All primes above 13 occupy exactly one of these residue classes.
constexpr unsigned long wheel_modulus = 30030;

inline const std::vector<unsigned long>& wheel_residues() {
    static const auto residues = [] {
        std::vector<unsigned long> result;
        for (unsigned long r = 1; r < wheel_modulus; ++r)
            if (std::gcd(r, wheel_modulus) == 1) result.push_back(r);
        return result;
    }();
    return residues;
}

// Number of eligible nonnegative integers strictly below x. This counts the
// partial blocks at both ends, so no valid primes are lost near bit boundaries.
inline mpz_class wheel_rank(const mpz_class& x) {
    mpz_class q;
    const auto r = mpz_fdiv_q_ui(q.get_mpz_t(), x.get_mpz_t(), wheel_modulus);
    const auto& residues = wheel_residues();
    q *= static_cast<unsigned long>(residues.size());
    q += static_cast<unsigned long>(std::lower_bound(residues.begin(), residues.end(), r) - residues.begin());
    return q;
}

class WheelSampler {
    mpz_class first_, count_;
    unsigned long index_bits_;
public:
    explicit WheelSampler(int bits) {
        if (bits < 5) throw std::invalid_argument("wheel requires at least 5 bits");
        mpz_class low = 1, high = 1;
        low <<= bits - 1;
        high <<= bits;
        first_ = wheel_rank(low);
        count_ = wheel_rank(high) - first_;
        const mpz_class last = count_ - 1;
        index_bits_ = mpz_sizeinbase(last.get_mpz_t(), 2);
    }

    const mpz_class& count() const { return count_; }
    std::size_t bytes() const { return (index_bits_ + 7) / 8; }

    bool from_index(mpz_class& candidate, const mpz_class& index) const {
        if (index < 0 || index >= count_) return false;
        const auto& residues = wheel_residues();
        mpz_class ordinal = first_ + index;
        const auto r = mpz_fdiv_q_ui(candidate.get_mpz_t(), ordinal.get_mpz_t(),
                                       static_cast<unsigned long>(residues.size()));
        candidate *= wheel_modulus;
        candidate += residues[r];
        return true;
    }

    bool sample(mpz_class& candidate, mpz_class& scratch,
                const unsigned char* data, std::size_t size) const {
        mpz_import(scratch.get_mpz_t(), size, 1, 1, 0, 0, data);
        mpz_fdiv_r_2exp(scratch.get_mpz_t(), scratch.get_mpz_t(), index_bits_);
        // Rejection rather than modulo reduction: every eligible index has
        // exactly equal probability for independent uniform random bytes.
        return from_index(candidate, scratch);
    }
};

inline std::vector<unsigned long> grouped_sieve(int limit, int skip_through = 2) {
    std::vector<bool> composite(static_cast<std::size_t>(limit) + 1, false);
    std::vector<unsigned long> products;
    unsigned long product = 1;
    for (int p = 3; p <= limit; p += 2) {
        if (composite[p]) continue;
        if (p <= limit / p)
            for (int i = p * p; i <= limit; i += 2 * p) composite[i] = true;
        if (p <= skip_through) continue;
        if (product > std::numeric_limits<unsigned long>::max() / static_cast<unsigned long>(p)) {
            products.push_back(product);
            product = 1;
        }
        product *= static_cast<unsigned long>(p);
    }
    if (product > 1) products.push_back(product);
    return products;
}

inline bool passes_groups(const mpz_class& candidate, const std::vector<unsigned long>& groups) {
    for (auto product : groups) {
        const auto remainder = mpz_fdiv_ui(candidate.get_mpz_t(), product);
        if (std::gcd(remainder, product) != 1) return false;
    }
    return true;
}
}
