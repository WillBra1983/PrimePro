// Teste do padrão T(p) soma e M(p) produto — usa GMP (mesma base do motor PPF).
// T(p) = soma dos primos nos primeiros p primos que são > p
// M(p) = produto dos mesmos; busca primo em M±k (k par pequeno)

#include <gmpxx.h>

#include <cstdint>
#include <iostream>
#include <string>
#include <vector>

static std::vector<uint32_t> primos_ate(uint32_t limite) {
    std::vector<bool> comp(limite + 1, false);
    std::vector<uint32_t> ps;
    if (limite < 2) return ps;
    for (uint32_t i = 2; i <= limite; ++i) {
        if (!comp[i]) {
            ps.push_back(i);
            if ((uint64_t)i * i <= limite) {
                for (uint32_t j = i * i; j <= limite; j += i) comp[j] = true;
            }
        }
    }
    return ps;
}

static bool parametro_eh_primo(uint32_t p) {
    if (p < 2) return false;
    auto ps = primos_ate(p);
    for (uint32_t q : ps) {
        if (q == p) return true;
        if (q > p) return false;
    }
    return false;
}

static std::vector<mpz_class> primeiros_n_primos(uint32_t n) {
    std::vector<mpz_class> out;
    out.reserve(n);
    mpz_class x = 2;
    while (out.size() < n) {
        if (mpz_probab_prime_p(x.get_mpz_t(), 25) > 0) out.push_back(x);
        mpz_nextprime(x.get_mpz_t(), x.get_mpz_t());
    }
    return out;
}

static bool eh_primo(const mpz_class& n) {
    if (n < 2) return false;
    return mpz_probab_prime_p(n.get_mpz_t(), 25) > 0;
}

static int distancia_ate_primo(const mpz_class& n, mpz_class* primo_mais_proximo) {
    if (eh_primo(n)) {
        if (primo_mais_proximo) *primo_mais_proximo = n;
        return 0;
    }
    mpz_class abaixo, acima;
    mpz_prevprime(abaixo.get_mpz_t(), n.get_mpz_t());
    mpz_nextprime(acima.get_mpz_t(), n.get_mpz_t());
    mpz_class d1 = n - abaixo;
    mpz_class d2 = acima - n;
    if (d1 <= d2) {
        if (primo_mais_proximo) *primo_mais_proximo = abaixo;
        return (int)mpz_get_si(d1.get_mpz_t());
    }
    if (primo_mais_proximo) *primo_mais_proximo = acima;
    return (int)mpz_get_si(d2.get_mpz_t());
}

static int menor_ajuste_par(const mpz_class& base, int max_k, int* k_out) {
    for (int k = 2; k <= max_k; k += 2) {
        for (int sgn : {1, -1}) {
            mpz_class t = base + sgn * k;
            if (t >= 2 && eh_primo(t)) {
                if (k_out) *k_out = sgn * k;
                return k;
            }
        }
    }
    if (k_out) *k_out = 0;
    return -1;
}

struct Resultado {
    uint32_t p = 0;
    mpz_class T;
    bool T_primo = false;
    int dist_T = 0;
    int corr_T = 0; // menor |k| com T+k primo, busca |k|<=25
    mpz_class M;
    int digitos_M = 0;
    int ajuste_M = 0; // k com M+k primo, pares ate 30
    int dist_M = -1;
};

static Resultado avaliar(uint32_t p) {
    Resultado r;
    r.p = p;
    auto lista = primeiros_n_primos(p);
    mpz_class soma_total = 0, soma_removida = 0, soma_resto = 0, prod_resto = 1;
    bool primeiro_prod = true;
    for (const auto& q : lista) {
        soma_total += q;
        if (q <= p) {
            soma_removida += q;
        } else {
            soma_resto += q;
            prod_resto *= q;
            primeiro_prod = false;
        }
    }
    r.T = soma_resto;
    r.T_primo = eh_primo(r.T);
    r.dist_T = distancia_ate_primo(r.T, nullptr);
    for (int k = 0; k <= 25; ++k) {
        for (int sgn : {1, -1}) {
            if (k == 0 && sgn < 0) continue;
            mpz_class t = r.T + sgn * k;
            if (t >= 2 && eh_primo(t)) {
                r.corr_T = (k == 0) ? 0 : sgn * k;
                goto done_T_corr;
            }
        }
    }
done_T_corr:
    if (!primeiro_prod) {
        r.M = prod_resto;
        r.digitos_M = (int)r.M.get_str().size();
        int k_found = 0;
        int par = menor_ajuste_par(r.M, 30, &k_found);
        r.ajuste_M = k_found;
        r.dist_M = (par >= 0) ? par : -1;
    }
    return r;
}

static void imprimir(const Resultado& r) {
    std::cout << "p=" << r.p
              << " T=" << r.T.get_str()
              << (r.T_primo ? " [PRIMO]" : "")
              << " dist_T=" << r.dist_T;
    if (r.corr_T != 0 || (!r.T_primo && r.dist_T > 0)) {
        std::cout << " corr_T=" << (r.corr_T >= 0 ? "+" : "") << r.corr_T;
    }
    if (r.digitos_M > 0) {
        std::cout << " | M digits=" << r.digitos_M;
        if (r.ajuste_M != 0) {
            std::cout << " M" << (r.ajuste_M >= 0 ? "+" : "") << r.ajuste_M << " primo";
        } else {
            std::cout << " M sem ajuste par<=30";
        }
    }
    std::cout << "\n";
}

int main(int argc, char** argv) {
  bool so_101 = false;
  uint32_t p_fixo = 0;
  for (int i = 1; i < argc; ++i) {
    std::string a = argv[i];
    if (a == "--101") so_101 = true;
    else if (a.rfind("--p=", 0) == 0) p_fixo = (uint32_t)std::stoul(a.substr(4));
  }

  std::cout << "=== Padrao T(p) / M(p) — primos consecutivos, corte em p ===\n\n";

  if (so_101 || p_fixo == 101) {
    auto r = avaliar(101);
    imprimir(r);
    mpz_class prox;
    mpz_nextprime(prox.get_mpz_t(), r.T.get_mpz_t());
    mpz_class ant;
    mpz_prevprime(ant.get_mpz_t(), r.T.get_mpz_t());
    std::cout << "Detalhe p=101: T=" << r.T.get_str()
              << " primo_ant=" << ant.get_str()
              << " primo_prox=" << prox.get_str() << "\n";
    return 0;
  }

  if (p_fixo > 0) {
    if (!parametro_eh_primo(p_fixo)) {
      std::cerr << p_fixo << " nao e primo (parametro invalido)\n";
      return 1;
    }
    imprimir(avaliar(p_fixo));
    return 0;
  }

  std::vector<uint32_t> params = primos_ate(200);
  int primeiro_dist_gt_25 = -1;
  int primeiro_M_ajuste_gt_25 = -1;

  std::cout << "--- Varredura T(p): distancia ao primo mais proximo ---\n";
  for (uint32_t p : params) {
    if (p > 120) break; // T ainda computavel; M explode depois
    auto r = avaliar(p);
    imprimir(r);
    if (primeiro_dist_gt_25 < 0 && r.dist_T > 25) primeiro_dist_gt_25 = (int)p;
    if (primeiro_M_ajuste_gt_25 < 0 && r.dist_M < 0 && r.digitos_M > 0) {
      // sem ajuste par <=30
    } else if (primeiro_M_ajuste_gt_25 < 0 && r.dist_M > 25) {
      primeiro_M_ajuste_gt_25 = (int)p;
    }
  }

  std::cout << "\n--- Parametros primos maiores (so T; M muito grande) ---\n";
  for (uint32_t p : {101u, 127u, 151u}) {
    if (!parametro_eh_primo(p)) continue;
    auto r = avaliar(p);
    imprimir(r);
  }

  std::cout << "\n--- M(p) com ajuste par (p ate 19) ---\n";
  for (uint32_t p : params) {
    if (p > 19) break;
    auto r = avaliar(p);
    if (r.digitos_M > 0 && r.ajuste_M != 0) {
      std::cout << "p=" << p << " M" << (r.ajuste_M >= 0 ? "+" : "") << r.ajuste_M
                << " (|" << r.ajuste_M << "|)\n";
    }
  }

  if (primeiro_dist_gt_25 > 0) {
    std::cout << "\nPrimeiro p com dist_T > 25: " << primeiro_dist_gt_25 << "\n";
  } else {
    std::cout << "\nNenhum p testado (ate 120) teve dist_T > 25.\n";
  }

  return 0;
}
