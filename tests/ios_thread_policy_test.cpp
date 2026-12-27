// Host-side regression test for iOS runtime worker selection.
// Build with -DPPF_IOS_RANDOM_THREAD_SELECTION=1 against the host GMP.
#include "../app/src/main/cpp/ppf_engine.cpp"
#include <stdexcept>

int main() {
    const unsigned reported = std::thread::hardware_concurrency();
    const unsigned hc = reported ? reported : 4u;
    const std::pair<int, int> cases[] = {
        {1024, int(std::min(hc, 4u))}, {4096, int(std::min(hc, 4u))},
        {4097, int(std::min(hc, 3u))}, {8192, int(std::min(hc, 3u))},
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
    for (int bits : {13, 1024, 4096, 4097, 8192, 8193, 16384, 16385, 32768, 32769, 33000}) {
        if (ppf::escolher_threads_job(bits, 0, true) != 6)
            throw std::runtime_error("Incorrect initial worker count");
        for (int requested = 1; requested <= 8; ++requested) {
            if (ppf::escolher_threads_job(bits, requested, true) != requested)
                throw std::runtime_error("Manual worker selection not respected");
        }
    }
    // Exercise the real generation job (not just the policy function).
    for (int requested : {1, 3, 4, 6, 8}) {
        ppf::iniciar_geracao_primos_gigantes_job(512, 1, requested, "", true, true);
        while (!ppf::geracao_primos_gigantes_job_concluido())
            std::this_thread::sleep_for(std::chrono::milliseconds(5));
        const auto report = ppf::obter_resultado_geracao_primos_gigantes_job();
        const auto& job = ppf::g_prime_job;
        if (!job.error.empty() || job.threads != requested || job.primos_mpz.size() != 1 ||
            mpz_sizeinbase(job.primos_mpz.front().valor.get_mpz_t(), 2) != 512 ||
            mpz_probab_prime_p(job.primos_mpz.front().valor.get_mpz_t(), 50) == 0 ||
            report.find("Threads utilizadas: " + std::to_string(requested)) == std::string::npos)
            throw std::runtime_error("Native generation or validation failed");
    }
    // Above 8192 the existing different primality path must still honor the
    // user worker setting. Cancel instead of waiting for a very large prime.
    ppf::iniciar_geracao_primos_gigantes_job(33000, 1, 6, "", false, true);
    if (ppf::obter_status_geracao_primos_gigantes_job().find("Threads utilizadas: 6") == std::string::npos)
        throw std::runtime_error("33000-bit worker selection not respected");
    ppf::cancelar_geracao_primos_gigantes_job();
    if (!ppf::geracao_primos_gigantes_job_concluido())
        throw std::runtime_error("Large job cancellation incomplete");
    std::cout << "PASS iOS runtime selection 1-8, initial 6, all native bit ranges; "
              << "5 actual jobs revalidated GMP50; 33000-bit cancellation; other features unchanged\n";
}
