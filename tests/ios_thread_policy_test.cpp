// Host-side regression test for the iOS-only compile-time experiment.
// Build with -DPPF_IOS_8192_THREADS=3, 4 or 8, against the host GMP.
#include "../app/src/main/cpp/ppf_engine.cpp"
#include <stdexcept>

int main() {
    const unsigned reported = std::thread::hardware_concurrency();
    const unsigned hc = reported ? reported : 4u;
    const int target = PPF_IOS_8192_THREADS == 8 ? 8 : static_cast<int>(std::min<unsigned>(hc, PPF_IOS_8192_THREADS));
    const std::pair<int, int> cases[] = {
        {1024, int(std::min(hc, 4u))}, {4096, int(std::min(hc, 4u))},
        {4097, target}, {8192, target},
        {8193, int(std::min(hc, 8u))}, {16384, int(std::min(hc, 8u))},
        {16385, int(std::min(hc, 2u))}, {32768, int(std::min(hc, 2u))},
        {32769, 1}
    };
    for (const auto& [bits, expected] : cases) {
        if (ppf::threads_adaptativas(bits) != expected ||
            ppf::escolher_threads_job(bits, 0) != expected) {
            throw std::runtime_error("Unexpected automatic selection at " + std::to_string(bits));
        }
    }
    std::cout << "PASS iOS policy cap=" << PPF_IOS_8192_THREADS
              << " host CPUs=" << hc << " actual 8192 selection=" << target
              << " other bit ranges unchanged\n";
}
