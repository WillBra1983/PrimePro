#ifndef PPF_C_API_H
#define PPF_C_API_H

#include <stdbool.h>
#include <stdint.h>

#ifdef __cplusplus
extern "C" {
#endif

const char* ppf_calcular_primos(int64_t n);
const char* ppf_calcular_primos_intervalo(int64_t lower, int64_t upper);
typedef struct PPFIntervalJob PPFIntervalJob;
PPFIntervalJob* ppf_interval_job_create(void);
void ppf_interval_job_cancel(PPFIntervalJob* job);
void ppf_interval_job_destroy(PPFIntervalJob* job);
int64_t ppf_interval_job_count(PPFIntervalJob* job);
// Stream a full TXT report to a dedicated temporary path; 1 complete, 0 cancelled,
// -1 I/O, -2 invalid range, -3 insufficient storage reserve.
int ppf_interval_job_write(PPFIntervalJob* job, int64_t lower, int64_t upper, const char* path);
const char* ppf_gerar_primos_grandes(int bits, int quantidade, const char* nome_arquivo, bool salvar_arquivo);
const char* ppf_super_primos_nativo(int bits, int quantidade, int threads, const char* caminho_arquivo);
bool ppf_testar_primalidade_gigante(const char* numero, int repeticoes);
// Per-operation local proof. Caller destroys only after run returns.
typedef struct PPFPrimeProofJob PPFPrimeProofJob;
PPFPrimeProofJob* ppf_prime_proof_create(int wait_ms);
int ppf_prime_proof_phase(PPFPrimeProofJob* job);
// 0 none, 1 deterministic 64-bit, 2 GMP definitive, 3 Lucas-Lehmer, 4 Pocklington, 5 elliptic proof.
int ppf_prime_proof_method(PPFPrimeProofJob* job);
void ppf_prime_proof_continue(PPFPrimeProofJob* job);
void ppf_prime_proof_cancel(PPFPrimeProofJob* job);
void ppf_prime_proof_destroy(PPFPrimeProofJob* job);
// -1 invalid/error, 0 composite, 1 probable only, 2 proved, 3 neither, 4 cancelled before screening.
int ppf_prime_proof_run(PPFPrimeProofJob* job, const char* input);
// Factorization phases: 5 rapid, 6 waiting for opt-in, 7 full, 4 finished.
// Reuse the proof job after a composite verdict. Result: 2 complete, 1 partial, -1 error.
int ppf_factor_job_run(PPFPrimeProofJob* job, const char* input, int quick_ms);
// Thread-safe snapshot, caller owns allocation (free with ppf_free_integer).
char* ppf_factor_job_copy_report(PPFPrimeProofJob* job);
enum {
    PPF_SPECIAL_TWINS,
    PPF_SPECIAL_SOPHIE,
    PPF_SPECIAL_COUSINS,
    PPF_SPECIAL_SEXY,
    PPF_SPECIAL_PALINDROMES,
    PPF_SPECIAL_FERMAT,
    PPF_SPECIAL_SIEVE_LIMIT = 10000000,
    PPF_SPECIAL_MAX_COUNT = 10000
};
bool ppf_special_primes_supported(int family, int64_t limit, int count);
const char* ppf_special_primes(int family, int64_t limit, int count);
const char* ppf_short_primes(int bits, int count);
const char* ppf_short_primes_com_threads(int bits, int count, int threads);
enum { PPF_SHORT_PRIME_MAX_BITS = 12 };
int ppf_short_prime_count(int bits);

bool ppf_legendre_report_supported(int64_t first, int64_t last);
const char* ppf_legendre_report(int64_t first, int64_t last);
int64_t ppf_legendre_max_n(void);
enum { PPF_LEGENDRE_MAX_DIGITS = 10000 };
const char* ppf_legendre_report_decimal(const char* first, const char* last);
const char* ppf_legendre_witness_decimal(const char* n);
// Returns the first prime strictly between the bounds, 0 if absent, or -1 for invalid bounds.
int64_t ppf_next_prime_between(int64_t lower, int64_t upper);
bool ppf_is_prime_u64(uint64_t number);
int64_t ppf_exact_stats_max(void);
const char* ppf_prime_stats(int64_t limit);
enum { PPF_APPROXIMATION_MAX_DIGITS = 100000 };
const char* ppf_prime_approximation(const char* limit);
enum { PPF_MERSENNE_LIST_MAX = 10000 };
const char* ppf_mersenne_report(int exponent, bool list);
enum { PPF_MERSENNE_DECIMAL_MAX = 136279841 };
bool ppf_write_mersenne_decimal(int exponent, const char* path);
enum { PPF_TRIAL_FACTOR_MAX = 10000 };
const char* ppf_factor_report(const char* number);
char* ppf_evaluate_integer(const char* input);
void ppf_free_integer(char* value);
enum { PPF_PERFECT_VERIFY, PPF_PERFECT_BY_LIMIT, PPF_PERFECT_BY_DIGITS };
int64_t ppf_perfect_verify_max(void);
const char* ppf_perfect_report(int mode, int64_t value);
const char* ppf_perfect_verify_decimal(const char* number);
enum { PPF_ODD_PERFECT_MAX_DIGITS = 12, PPF_ODD_PERFECT_MAX_ATTEMPTS = 100000 };
typedef struct {
    int64_t next;
    int64_t found;
    int tested;
} PPFOddPerfectBatch;
PPFOddPerfectBatch ppf_scan_odd_perfect(int64_t first, int64_t last, int attempts);
int ppf_arcade_points(int number, bool prime, bool capture);
int ppf_arcade_add_score(int score, int points);
int ppf_arcade_stage(int score, bool flight);
int ppf_arcade_phase_target(int stage, bool flight);
int ppf_arcade_phase_duration_ms(bool flight);
enum {
    PPF_ARCADE_PHASE_RUNNING,
    PPF_ARCADE_PHASE_PASSED,
    PPF_ARCADE_PHASE_BELOW_TARGET,
    PPF_ARCADE_PHASE_CRASHED
};
int ppf_arcade_phase_outcome(int stage, bool flight, int elapsed_ms, int points, bool crashed);
enum {
    PPF_ARCADE_CAMPAIGN_STAGES = 52,
    PPF_ARCADE_REGULAR = 0, PPF_ARCADE_ARMED, PPF_ARCADE_REPAIR
};
typedef struct { int exponent, prefix, health, pattern; } PPFArcadeBoss;
PPFArcadeBoss ppf_arcade_boss(int stage);
int ppf_arcade_enemy_role(bool prime, bool flight, int stage, uint32_t seed);
int ppf_arcade_add_charge(int charge, int prime);
int ppf_arcade_boss_damage(int charge);
int ppf_arcade_flight_outcome(int lives, int boss_health);
enum { PPF_ARCADE_LOOT_NONE, PPF_ARCADE_LOOT_LIFE, PPF_ARCADE_LOOT_PART, PPF_ARCADE_LOOT_WEAPON, PPF_ARCADE_LOOT_SHIELD };
enum { PPF_ARCADE_PICKUP_SHIELD_MS = 4500, PPF_ARCADE_SHIELD_INTERCEPT = 54 };
int ppf_arcade_boss_drops(int before, int after, int maximum);
bool ppf_arcade_shield_intercepts(double dx, double dy);
int ppf_arcade_flight_duration_ms(int stage);
int ppf_arcade_boss_scale_percent(int stage);
int ppf_arcade_boss_escorts(int stage);
int ppf_arcade_flight_loot(int stage, int destroyed);
int ppf_arcade_upgrade_damage(int charge, int weapon_level);
int ppf_arcade_max_lives(int parts);
int ppf_arcade_boss_guard_cycle_ms(int stage);
int ppf_arcade_boss_guard_window_ms(int stage);
bool ppf_arcade_boss_guarded(int stage, int boss_elapsed_ms, bool has_escort);
int ppf_arcade_flight_zone(int stage, bool approach);

enum { PPF_DRIVE_STAGES = 6, PPF_DRIVE_RIVALS = 7, PPF_DRIVE_CARS = 3, PPF_DRIVE_PARTS = 8 };
typedef struct { double distance, speed, lateral, cooldown; int lane; double finishTime; } PPFDriveRival;
typedef struct {
    double top, acceleration, grip, engine_brake, gearing, boost_time, boost_strength, recovery;
} PPFDriveSpec;
typedef struct {
    double distance, elapsed, speed, lateral, turn, boost, impact;
    int stage, nextPickup, collected, lastPrime, finished, laps, manual, gear;
    int car;
    uint32_t parts;
    int rewardPart;
    double warpRemaining, warpTotal;
    double lapStarted, bestLap;
    PPFDriveRival rivals[PPF_DRIVE_RIVALS];
} PPFDriveRace;
typedef struct { double distance, lateral; int prime; } PPFDriveMarker;
typedef struct { double distance; int digit; } PPFDriveGlyph;
typedef struct { double x, y, scale; } PPFDriveProjection;
typedef struct { double x, y; } PPFDriveGate;
PPFDriveRace ppf_drive_start(int stage, int laps, bool manual);
PPFDriveSpec ppf_drive_spec(int car, uint32_t parts);
void ppf_drive_equip(PPFDriveRace* race, int car, uint32_t parts);
void ppf_drive_step(PPFDriveRace* race, double steer, double throttle, bool clutch, double seconds);
void ppf_drive_step_with_brake(PPFDriveRace* race, double steer, double throttle, double brake, bool clutch, double seconds);
PPFDriveGate ppf_drive_gate_at(int gear);
PPFDriveGate ppf_drive_gate_move(PPFDriveGate gate, double x, double y);
int ppf_drive_gate_gear(PPFDriveGate gate);
void ppf_drive_shift(PPFDriveRace* race, int gear, bool clutch, bool accelerating);
double ppf_drive_turn_demand(int stage, double distance, double speed);
double ppf_drive_tilt(double horizontal_gravity, double neutral_gravity);
double ppf_drive_length(int stage);
double ppf_drive_ahead(int stage, double from, double to);
int ppf_drive_current_lap(const PPFDriveRace* race);
int ppf_drive_first_road_marker(int stage, double distance);
double ppf_drive_curve(int stage, double distance);
double ppf_drive_shore(int stage, double distance);
double ppf_drive_sign_ahead(int stage, double distance, double metres);
PPFDriveMarker ppf_drive_marker(int stage, int index, bool bonus);
int ppf_drive_bonus_part(int stage, int index);
PPFDriveGlyph ppf_drive_glyph(PPFDriveMarker road_number, int index);
PPFDriveMarker ppf_drive_rival(const PPFDriveRace* race, int index);
int ppf_drive_place(const PPFDriveRace* race);
PPFDriveProjection ppf_drive_project(const PPFDriveRace* race, double ahead, double lateral);
PPFDriveProjection ppf_flight_projection(double x, double y, double z, double yaw, double pitch);
PPFDriveProjection ppf_flight_star(int index, double yaw, double pitch);
typedef struct { double x, y, vx, forward; } PPFFlightAim;
typedef struct { double lateral, lead, interval; } PPFFlightPlan;
PPFFlightAim ppf_flight_aim(double screenX, double screenY, double muzzleGap, double travel, double speed);
PPFFlightPlan ppf_flight_plan(int sector, int seed, bool commander, double time, double enemy,
                              double player, double playerVelocity, double travel, double threat);
int ppf_arcade_vehicle(int stage);
typedef struct {
    int max_frame_ms;
    int spawn_start_ms;
    int shot_cooldown_ms;
    int shield_ms;
    int hit_grace_ms;
    int runner_x;
    int floor_y;
    int runner_center;
    int ship_y;
    int ship_margin;
    int control_height;
    int spawn_margin;
    int shot_offset;
    int shot_speed;
    int lives;
} PPFArcadeRules;

typedef struct {
    int number;
    bool prime;
    int speed;
    int delay_ms;
    int lane;
} PPFArcadeSpawn;

enum {
    PPF_ARCADE_RUNNER,
    PPF_ARCADE_RUNNER_NUMBER,
    PPF_ARCADE_SHIP,
    PPF_ARCADE_SPACE_PRIME,
    PPF_ARCADE_SPACE_COMPOSITE,
    PPF_ARCADE_SHOT,
    PPF_ARCADE_LANE_MAX = 10000
};

PPFArcadeRules ppf_arcade_rules(void);
PPFArcadeSpawn ppf_arcade_spawn(bool flight, int score, uint32_t seed, int previous_number);
bool ppf_arcade_collides(int first, double x1, double y1, int second, double x2, double y2);
enum {
    PPF_ARCADE_CONTACT_NONE,
    PPF_ARCADE_CONTACT_RESCUE,
    PPF_ARCADE_CONTACT_SHIELD,
    PPF_ARCADE_CONTACT_DAMAGE
};
int ppf_arcade_flight_contact(bool prime, bool shield, bool invulnerable);

enum {
    PPF_MATCH_SIDE = 6,
    PPF_MATCH_CELLS = 36,
    PPF_MATCH_MAX_GROUPS = 24,
    PPF_MATCH_MAX_LEVELS = 24,
    PPF_MATCH_HISTORY_MAX = 50,
    PPF_MATCH_PREVIEW_MS = 2000,
    PPF_MATCH_VALUE_TICKETS = 10857600,
    PPF_MATCH_TILE_VALUE_MAX = 149,
    PPF_MATCH_BLACK = 99
};

enum {
    PPF_MATCH_HAMMER,
    PPF_MATCH_PLUS_1,
    PPF_MATCH_PLUS_2,
    PPF_MATCH_PLUS_3,
    PPF_MATCH_SHUFFLE,
    PPF_MATCH_SWAP,
    PPF_MATCH_COPY_COLOR,
    PPF_MATCH_POLISH_UP,
    PPF_MATCH_POLISH_DOWN,
    PPF_MATCH_ROW_RAY,
    PPF_MATCH_COLUMN_RAY,
    PPF_MATCH_HINT,
    PPF_MATCH_MULTIPLIER
};

typedef struct {
    uint64_t blast_mask;
    uint64_t credited_mask;
    int64_t points;
    int64_t black_value;
    int blast_kind; /* legacy: generation matches never clear neighbours */
    int output_color; /* -1: no retained tile; 99: G1; 100: G2; etc. */
} PPFMatchResult;

int ppf_match_groups(const int32_t* colors, uint64_t occupied, uint64_t* masks);
PPFMatchResult ppf_match_resolve(const int32_t* values, uint64_t black,
                                 uint64_t group, uint64_t matched,
                                 uint64_t already_credited, int64_t sum);
PPFMatchResult ppf_match_resolve_generation(const int32_t* colors, uint64_t group, int64_t sum);
enum { PPF_MATCH_PLAYING, PPF_MATCH_BONUS_PLAY, PPF_MATCH_FINISHED_SUCCESS, PPF_MATCH_FINISHED_PARTIAL };
int ppf_match_phase_state(int64_t score, int64_t target, int moves);
int ppf_match_level_target(int level);
int ppf_match_level_moves(int level);
int ppf_match_percent(int score, int target);
int ppf_match_stars(int score, int target);
uint32_t ppf_match_level_powers(int level);
uint32_t ppf_match_victory_rewards(int wins);
int ppf_match_draw_value(int ticket);
bool ppf_match_local_pattern(const int32_t* values, const int32_t* colors, int index, int value, int color);
int ppf_match_polished_value(int value, int color, int delta);

void ppf_iniciar_geracao_job(int bits, int quantidade, int threads, const char* caminho_arquivo);
bool ppf_iniciar_primos_aleatorios_job(int bits, int quantidade, const char* caminho_arquivo);
bool ppf_iniciar_primos_aleatorios_job_com_threads(int bits, int quantidade, int threads, const char* caminho_arquivo);
bool ppf_iniciar_primos_comprovados_job(int bits, int quantidade, int threads, const char* caminho_arquivo);
const char* ppf_obter_status_job(void);
bool ppf_geracao_job_concluido(void);
const char* ppf_obter_resultado_job(void);
const char* ppf_obter_resultado_com_certificado_job(void);
void ppf_cancelar_job(void);

void ppf_release_string(const char* ptr);

// Adjacent equal-number chains and free prime-pair attempts. Zero is a tile;
// occupancy is stored separately. All values and scores are signed 64-bit.
enum { PPF_CHAIN_CELLS = 20, PPF_CHAIN_SNAPSHOT = 64 };
typedef struct PPFChain PPFChain;
PPFChain* ppf_chain_create(uint32_t seed);
void ppf_chain_destroy(PPFChain* game);
void ppf_chain_snapshot(const PPFChain* game, int64_t* output, int count);
bool ppf_chain_restore(PPFChain* game, const int64_t* input, int count);
// Drag: distinct orthogonal neighbours, all equal to the first original tile.
// Return 1 on accumulation; -1 invalid path; -2 value out of bounds.
int ppf_chain_drag(PPFChain* game, const int32_t* path, int count);
// Pair: any two occupied cells. 2 = prime, 3 = compound, -1 invalid.
// Both pieces disappear, including on a nonprime attempt (zero points).
int ppf_chain_pair(PPFChain* game, int first, int second);
// 0 undo; 1 rearrange existing pieces; 2 fresh practice session.
bool ppf_chain_action(PPFChain* game, int action);

// Native vertical shooter. Coordinates: 360 x 640, Y down. Independent per view.
// Snapshot header documented in docs/RESGATE_ARCADE.md; entities are 8 floats each.
enum { PPF_SHOOTER_STAGES = 3, PPF_SHOOTER_CAPACITY = 256,
       PPF_SHOOTER_HEADER = 64, PPF_SHOOTER_SNAPSHOT = 64 + 256 * 8 };
typedef struct PPFShooter PPFShooter;
PPFShooter* ppf_shooter_create(int stage, uint32_t seed);
void ppf_shooter_destroy(PPFShooter* game);
void ppf_shooter_step(PPFShooter* game, double seconds);
void ppf_shooter_move(PPFShooter* game, float x, float y);
// 0 start/resume, 1 pause, 2 pulse, 3..5 weapon, 6 retry, 7 next (win only).
void ppf_shooter_action(PPFShooter* game, int action);
void ppf_shooter_snapshot(const PPFShooter* game, float* output, int count);

#ifdef __cplusplus
}
#endif

#endif
