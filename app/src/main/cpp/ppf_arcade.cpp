#include "ppf_c_api.h"

#include <algorithm>
#include <array>
#include <cmath>
#include <limits>
#include <random>
#include "ppf_shooter.inc"

namespace {
constexpr PPFArcadeRules rules = {
    33, 1200, 185, 2500, 800,
    72, 58, 26, 104, 36, 56, 30, 36, 420, 3
};

// Bounds relative to the logical centre; the vertical axis points up.
struct Bounds { int left; int right; int bottom; int top; };
constexpr Bounds collision_boxes[] = {
    {-19, 19, -21, 22},   // runner
    {-20, 20, -19, 22},   // runner number
    {-27, 27, -24, 30},   // ship
    {-22, 22, -22, 22},   // prime in flight
    {-20, 20, -20, 20},   // composite in flight
    {-7, 7, -12, 32}      // shot
};
}

int ppf_arcade_points(int number, bool prime, bool capture) {
    // Pass and destroy award composites; capture awards primes.
    return number >= 2 && prime == capture ? number : 0;
}

int ppf_arcade_stage(int score, bool flight) {
    return score > 0 ? score / (flight ? 600 : 450) : 0;
}

int ppf_arcade_phase_target(int stage, bool flight) {
    if (stage < 0) return 0;
    return (flight ? 600 : 450) + std::min(stage, 12) * (flight ? 45 : 35);
}

int ppf_arcade_phase_duration_ms(bool flight) {
    return flight ? 50000 : 40000;
}

int ppf_arcade_phase_outcome(int stage, bool flight, int elapsed_ms, int points, bool crashed) {
    if (crashed) return PPF_ARCADE_PHASE_CRASHED;
    if (elapsed_ms < ppf_arcade_phase_duration_ms(flight)) return PPF_ARCADE_PHASE_RUNNING;
    return points >= ppf_arcade_phase_target(stage, flight) ? PPF_ARCADE_PHASE_PASSED : PPF_ARCADE_PHASE_BELOW_TARGET;
}

PPFArcadeBoss ppf_arcade_boss(int stage) {
    constexpr int exponents[] = {
        2,3,5,7,13,17,19,31,61,89,107,127,521,607,1279,2203,2281,3217,4253,4423,9689,9941,
        11213,19937,21701,23209,44497,86243,110503,132049,216091,756839,859433,1257787,1398269,
        2976221,3021377,6972593,13466917,20996011,24036583,25964951,30402457,32582657,37156667,
        42643801,43112609,57885161,74207281,77232917,82589933,136279841
    };
    // Leading decimal digits of 2^p - 1; the large integers need not be constructed in the game.
    constexpr int prefixes[] = {
        3,7,31,127,819,131,524,214,230,618,162,170,686,531,104,147,446,259,190,285,478,346,
        281,431,448,402,854,536,521,512,746,174,129,412,814,623,127,437,924,125,299,122,315,
        124,202,169,316,581,300,467,148,881
    };
    static_assert(sizeof(exponents) / sizeof(int) == PPF_ARCADE_CAMPAIGN_STAGES, "Boss exponent count");
    static_assert(sizeof(prefixes) / sizeof(int) == PPF_ARCADE_CAMPAIGN_STAGES, "Boss prefix count");
    if (stage < 0 || stage >= PPF_ARCADE_CAMPAIGN_STAGES) return {};
    return {exponents[stage], prefixes[stage], 175 + stage * 11 + stage * stage / 3, stage % 3};
}

int ppf_arcade_enemy_role(bool prime, bool flight, int stage, uint32_t seed) {
    if (prime) return PPF_ARCADE_REGULAR;
    if (flight && seed % 13 == 0) return PPF_ARCADE_ARMED;
    return seed % 100 < 24u + static_cast<unsigned>(std::min(12, std::max(0, stage)))
        ? PPF_ARCADE_ARMED : PPF_ARCADE_REGULAR;
}

int ppf_arcade_add_charge(int charge, int prime) {
    const int current = std::min(100, std::max(0, charge));
    return current + std::min(100 - current, std::min(16, std::max(1, prime / 4)));
}

int ppf_arcade_boss_damage(int charge) {
    return 8 + std::min(100, std::max(0, charge)) / 12;
}

int ppf_arcade_flight_outcome(int lives, int boss_health) {
    if (lives <= 0) return PPF_ARCADE_PHASE_CRASHED;
    return boss_health == 0 ? PPF_ARCADE_PHASE_PASSED : PPF_ARCADE_PHASE_RUNNING;
}

int ppf_arcade_flight_duration_ms(int stage) {
    stage = std::min(PPF_ARCADE_CAMPAIGN_STAGES - 1, std::max(0, stage));
    return ppf_arcade_phase_duration_ms(true) + stage * 1600;
}

int ppf_arcade_boss_scale_percent(int stage) {
    return 100 + std::min(65, std::min(33, std::max(0, stage)) * 2);
}

int ppf_arcade_boss_escorts(int stage) {
    if (stage < 1) return 0;
    return 1 + std::min(2, stage / 10);
}

int ppf_arcade_flight_loot(int stage, int destroyed) {
    if (destroyed <= 0) return PPF_ARCADE_LOOT_NONE;
    const int slot = destroyed % (stage >= 12 ? 7 : 6);
    if (slot == 2) return PPF_ARCADE_LOOT_LIFE;
    if (slot == 4) return PPF_ARCADE_LOOT_PART;
    if (slot == 5) return PPF_ARCADE_LOOT_WEAPON;
    return PPF_ARCADE_LOOT_NONE;
}

int ppf_arcade_boss_drops(int before, int after, int maximum) {
    if (maximum <= 0 || after <= 0 || before <= after) return 0;
    const int marks[] = {75, 50, 25};
    int drops = 0;
    for (int i = 0; i < 3; i++) {
        const auto threshold = static_cast<int64_t>(maximum) * marks[i];
        if (static_cast<int64_t>(before) * 100 > threshold && static_cast<int64_t>(after) * 100 <= threshold) {
            drops |= 1 << i;
        }
    }
    return drops;
}

bool ppf_arcade_shield_intercepts(double dx, double dy) {
    return dx * dx + dy * dy <= PPF_ARCADE_SHIELD_INTERCEPT * PPF_ARCADE_SHIELD_INTERCEPT;
}

int ppf_arcade_upgrade_damage(int charge, int weapon_level) {
    return ppf_arcade_boss_damage(charge) + std::min(12, std::max(0, weapon_level)) * 2;
}

int ppf_arcade_max_lives(int parts) {
    return 5 + std::min(12, std::max(0, parts)) / 3;
}

int ppf_arcade_boss_guard_cycle_ms(int stage) {
    return 4600 - std::min(30, std::max(0, stage)) * 32;
}

int ppf_arcade_boss_guard_window_ms(int stage) {
    return 1050 + std::min(30, std::max(0, stage)) * 14;
}

bool ppf_arcade_boss_guarded(int stage, int boss_elapsed_ms, bool has_escort) {
    return has_escort || std::max(0, boss_elapsed_ms) % ppf_arcade_boss_guard_cycle_ms(stage)
        < ppf_arcade_boss_guard_window_ms(stage);
}

int ppf_arcade_flight_zone(int stage, bool approach) {
    if (stage == PPF_ARCADE_CAMPAIGN_STAGES - 2) return 4;
    if (stage >= PPF_ARCADE_CAMPAIGN_STAGES - 1) return approach ? 1 : 3;
    stage = std::max(0, stage);
    const int base = (stage / 4 + stage / 17) % 4;
    return approach ? (base + 1 + stage % 3) % 4 : base;
}

namespace {
double drive_clamp(double v, double low, double high) {
    return std::min(high, std::max(low, v));
}
int drive_stage(int stage) { return std::clamp(stage, 0, PPF_DRIVE_STAGES - 1); }
constexpr uint32_t drive_parts = (1u << PPF_DRIVE_PARTS) - 1;
constexpr double drive_lanes[] = {-0.57, 0, 0.57};
}

PPFDriveRace ppf_drive_start(int stage, int laps, bool manual) {
    PPFDriveRace race{};
    race.stage = drive_stage(stage);
    race.laps = std::clamp(laps, 1, 5);
    race.manual = manual;
    race.gear = 1;
    race.rewardPart = -1;
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) {
        const int lane = (i % 2 == 0) ? 0 : 2;
        race.rivals[i] = {12.0 + (i / 2) * 12.0, 0, drive_lanes[lane], 0.65 + i * 0.16, lane};
    }
    return race;
}

PPFDriveSpec ppf_drive_spec(int car, uint32_t parts) {
    constexpr PPFDriveSpec base[] = {
        {59, 9.0, 1.00, 4.3, 1.00, 1.0, 1.0, 0},
        {55, 9.7, 1.18, 4.5, 0.96, 1.0, 1.0, 0},
        {64, 8.6, 0.91, 4.0, 1.06, 1.0, 1.0, 0}
    };
    auto spec = base[std::clamp(car, 0, PPF_DRIVE_CARS - 1)];
    if (parts & (1u << 0)) { spec.top += 3; spec.acceleration += 2.1; }
    if (parts & (1u << 1)) spec.grip += 0.24;
    if (parts & (1u << 2)) { spec.grip += 0.13; spec.engine_brake += 0.5; }
    if (parts & (1u << 3)) { spec.top -= 4; spec.acceleration += 1.6; spec.gearing *= 0.87; }
    if (parts & (1u << 4)) spec.engine_brake += 2.9;
    if (parts & (1u << 5)) { spec.boost_time *= 1.55; spec.boost_strength *= 1.65; }
    if (parts & (1u << 6)) spec.recovery += 5.5;
    if (parts & (1u << 7)) { spec.top -= 2; spec.grip += 0.21; }
    return spec;
}

void ppf_drive_equip(PPFDriveRace* race, int car, uint32_t parts) {
    if (!race || race->elapsed != 0) return;
    race->car = std::clamp(car, 0, PPF_DRIVE_CARS - 1);
    race->parts = parts & drive_parts;
}

double ppf_drive_length(int stage) {
    return 1850 + drive_stage(stage) * 340;
}

double ppf_drive_ahead(int stage, double from, double to) {
    const double length = ppf_drive_length(stage);
    const double gap = std::fmod(to - from, length);
    return gap < 0 ? gap + length : gap;
}

static double drive_track_gap(int stage, double from, double to) {
    return std::remainder(to - from, ppf_drive_length(stage));
}

int ppf_drive_current_lap(const PPFDriveRace* race) {
    return race ? std::min(race->laps, 1 + static_cast<int>(race->distance / ppf_drive_length(race->stage))) : 0;
}

static int drive_road_markers(int stage) {
    return 1 + static_cast<int>((ppf_drive_length(stage) - 165) / 194);
}

int ppf_drive_first_road_marker(int stage, double distance) {
    const double length = ppf_drive_length(stage);
    const int cycle = static_cast<int>(distance / length);
    return cycle * drive_road_markers(stage) + std::max(0, static_cast<int>((distance - cycle * length - 162) / 194));
}

double ppf_drive_sign_ahead(int stage, double distance, double metres) {
    const double lap = ppf_drive_length(stage);
    if (!(metres >= 0 && metres < lap)) return 0;
    const double ahead = ppf_drive_ahead(stage, distance, metres);
    return ahead >= 4 && ahead <= 245 ? ahead : 0;
}

double ppf_drive_curve(int stage, double distance) {
    stage = drive_stage(stage);
    const double shift = stage * 0.71;
    const double sweep[] = {1.02, 1.36, 0.95, 1.22, 1.10, 1.50};
    const double angle = distance * 6.283185307179586 / ppf_drive_length(stage);
    const double loops = std::round(ppf_drive_length(stage) / (115 * 6.283185307179586));
    return sweep[stage] * (0.61 * std::sin(angle * loops + shift)
                          + 0.29 * std::sin(angle * loops * 2 - shift));
}

double ppf_drive_turn_demand(int stage, double distance, double speed) {
    const double bend = ppf_drive_curve(stage, distance + 28) - ppf_drive_curve(stage, distance);
    return drive_clamp(bend * (2.4 + 3.6 * speed / 58), -2.8, 2.8);
}

double ppf_drive_shore(int stage, double distance) {
    if (stage != 0 && stage != 4) return 0;
    const double progress = std::fmod(std::max(0.0, distance), ppf_drive_length(stage)) / ppf_drive_length(stage);
    const auto ease = [](double x) {
        x = drive_clamp(x, 0, 1);
        return x * x * (3 - 2 * x);
    };
    const double arrive = stage == 0 ? ease((progress - 0.03) / 0.27) : ease(progress / 0.17);
    const double depart = stage == 0 ? ease((progress - 0.72) / 0.28) : ease((progress - 0.82) / 0.18);
    const double cove = 0.47 * (1 + std::sin(distance / 86 + stage));
    const double inlet = stage == 4 ? 0.50 * (1 + std::sin(distance / 215)) : 0;
    // Right-hand shore, in road half-widths. Keep it outside the driving surface.
    return 1.48 + cove + inlet + 15 * (1 - arrive + depart);
}

PPFDriveMarker ppf_drive_marker(int stage, int index, bool bonus) {
    if (index < 0 || index > 200) return {};
    stage = drive_stage(stage);
    const int small[] = {2, 3, 5, 7, 11, 13, 17, 19, 23, 29};
    const int mirrors[] = {101, 131, 151, 181, 191, 313, 353, 373, 383};
    const int large[] = {101, 997, 7919, 104729, 1299709, 15485863, 32452843, 49979687};
    const double lanes[] = {-0.62, 0, 0.62};
    uint32_t jitter = (static_cast<uint32_t>(index) + 1) * 0x9e3779b9u + static_cast<uint32_t>(stage) * 0x85ebca6bu;
    jitter ^= jitter >> 16;
    const int count = drive_road_markers(stage), spot = index % count;
    const double distance = bonus ? 465 + index * 900 + jitter % 280
                                  : (index / count) * ppf_drive_length(stage) + 92 + spot * 194;
    const int prime = !bonus ? large[(spot + stage * 2) % 8]
        : ppf_drive_bonus_part(stage, index) < 0 ? mirrors[(index / 4 + stage) % 9] : small[(index * 3 + stage) % 10];
    return {distance, bonus ? lanes[(index * 7 + stage) % 3] : 0, prime};
}

int ppf_drive_bonus_part(int stage, int index) {
    if (index < 0 || index % 4 == 1) return -1;
    constexpr int parts[] = {1, 6, 0, 2, 4, 7, 3, 5};
    return parts[(index / 4 + index % 4 + drive_stage(stage)) % 8];
}

PPFDriveGlyph ppf_drive_glyph(PPFDriveMarker road_number, int index) {
    if (road_number.prime <= 0 || index < 0) return {};
    int leading = 1, digits = 1;
    for (int value = road_number.prime; value >= 10; value /= 10) { leading *= 10; ++digits; }
    if (index >= digits) return {};
    for (int i = 0; i < index; ++i) leading /= 10;
    return {road_number.distance + index * 7.0, (road_number.prime / leading) % 10};
}

PPFDriveMarker ppf_drive_rival(const PPFDriveRace* race, int index) {
    if (!race || index < 0 || index >= PPF_DRIVE_RIVALS) return {};
    const auto& rival = race->rivals[index];
    return {rival.distance, rival.lateral, 0};
}

int ppf_drive_place(const PPFDriveRace* race) {
    if (!race) return 0;
    int place = 1;
    for (const auto& rival : race->rivals) {
        if (race->finished ? rival.finishTime > 0 && rival.finishTime < race->elapsed
                           : rival.distance > race->distance) place++;
    }
    return place;
}

PPFDriveProjection ppf_drive_project(const PPFDriveRace* race, double ahead, double lateral) {
    if (!race) return {};
    const double z = std::max(0.0, ahead);
    const double scale = 12 / (z + 12);
    const double bend = ppf_drive_curve(race->stage, race->distance + z)
        - ppf_drive_curve(race->stage, race->distance);
    const double glance = race->turn * 0.16 * (1 - scale);
    const double hills = 18.84955592153876 / ppf_drive_length(race->stage);
    const double rise = 0.025 * (std::sin((race->distance + z) * hills) - std::sin(race->distance * hills));
    return {0.5 + bend * (1 - scale) * 0.32 - glance + (lateral - race->lateral) * 0.70 * scale,
            0.34 + 0.64 * scale + rise * scale, scale};
}
double ppf_drive_tilt(double horizontal_gravity, double neutral_gravity) {
    const double angle = std::asin(drive_clamp(horizontal_gravity, -1, 1));
    const double neutral = std::asin(drive_clamp(neutral_gravity, -1, 1));
    const double delta = angle - neutral;
    const double response = drive_clamp((std::abs(delta) - 0.045) / 0.32, 0, 1);
    return std::copysign(response, delta);
}

PPFDriveProjection ppf_flight_projection(double x, double y, double z, double yaw, double pitch) {
    const double cy = std::cos(yaw), sy = std::sin(yaw);
    const double cp = std::cos(pitch), sp = std::sin(pitch);
    const double forward = sy * x + cy * z;
    const double depth = sp * y + cp * forward;
    if (depth <= 0.11) return {};
    const double px = (cy * x - sy * z) / depth;
    const double py = (cp * y - sp * forward) / depth;
    if (std::abs(px) > 5 || std::abs(py) > 2.5) return {};
    return {px, py, std::min(2.2, 0.85 / depth)};
}

PPFDriveProjection ppf_flight_star(int index, double yaw, double pitch) {
    if (index < 0 || index >= 160) return {};
    const double y = 1 - 2 * (index + 0.5) / 160;
    const double r = std::sqrt(1 - y * y);
    const double theta = index * 2.399963229728653;
    return ppf_flight_projection(r * std::cos(theta), y, r * std::sin(theta), yaw, pitch);
}

PPFFlightAim ppf_flight_aim(double screenX, double screenY, double muzzleGap, double travel, double speed) {
    const double origin = 0.85 + std::max(0.0, muzzleGap) * 3.2;
    const double far = origin + std::max(0.32, travel) * 3.2;
    const double y = drive_clamp(screenY, 0.23 / far, 0.23 / (origin + 0.72));
    const double z = 0.23 / y;
    const double forward = (z - origin) / 3.2;
    const double x = drive_clamp(screenX, -1.20, 1.20);
    const double dx = x * z / 0.85;
    const double scale = std::max(0.0, speed) / std::hypot(dx, forward);
    return {x, y, dx * scale, forward * scale};
}

PPFFlightPlan ppf_flight_plan(int sector, int seed, bool commander, double time, double enemy,
                              double player, double playerVelocity, double travel, double threat) {
    const uint32_t key = static_cast<uint32_t>(seed) * 0x9e3779b9u;
    const int style = static_cast<int>((key >> 12) % 3);
    const double pressure = drive_clamp(sector / 51.0, 0, 1);
    const double lead = drive_clamp(player + drive_clamp(playerVelocity, -0.72, 0.72)
        * drive_clamp(travel, 0.18, 0.62) * (0.38 + 0.51 * pressure), 0.07, 0.93);
    const double side = std::sin(time * (0.86 + style * 0.21) + (key & 1023u) / 91.0);
    double target = lead + side * (style == 1 ? 0.25 : style == 2 ? 0.14 : 0.062);
    if (std::isfinite(threat) && std::abs(threat) <= 0.15) {
        double away = threat > 0.008 ? -1 : threat < -0.008 ? 1 : side >= 0 ? 1 : -1;
        if (enemy > 0.79 && away > 0) away = -1;
        if (enemy < 0.21 && away < 0) away = 1;
        target = enemy + away * (0.14 + pressure * 0.09);
    }
    target = drive_clamp(target, commander ? 0.16 : 0.08, commander ? 0.84 : 0.92);
    const double cap = (commander ? 0.15 : 0.20) + pressure * (commander ? 0.09 : 0.12);
    const double lateral = drive_clamp((target - enemy) * 1.24, -cap, cap);
    const double interval = (commander ? 1.68 : 2.14) - pressure * (commander ? 0.62 : 0.76)
        + 0.13 * style + 0.13 * side;
    return {lateral, lead, interval};
}

PPFDriveGate ppf_drive_gate_at(int gear) {
    if (gear < 1 || gear > 5) return {0.50, 0.50};
    return {0.18 + ((gear - 1) / 2) * 0.32, gear % 2 ? 0.18 : 0.82};
}

PPFDriveGate ppf_drive_gate_move(PPFDriveGate gate, double x, double y) {
    if (gate.y != 0.50) {
        const bool sameColumn = std::abs(x - gate.x) <= 0.13;
        if (y < 0.44 && (gate.y < 0.50 || sameColumn)) return {gate.x, std::max(0.18, y)};
        if (y > 0.56 && (gate.y > 0.50 || (sameColumn && gate.x < 0.66))) return {gate.x, std::min(0.82, y)};
        return {gate.x, 0.50};
    }
    if (y >= 0.44 && y <= 0.56) return {drive_clamp(x, 0.18, 0.82), 0.50};
    const int column = x < 0.34 ? 0 : x > 0.66 ? 2 : 1;
    const double lane = 0.18 + column * 0.32;
    if (std::abs(x - lane) > 0.13 || std::abs(gate.x - lane) > 0.13 || (column == 2 && y > 0.56))
        return gate;
    return {lane, drive_clamp(y, 0.18, 0.82)};
}

int ppf_drive_gate_gear(PPFDriveGate gate) {
    if (gate.y == 0.50) return 0;
    if (gate.y > 0.30 && gate.y < 0.70) return -1;
    const int column = gate.x < 0.34 ? 0 : gate.x > 0.66 ? 2 : 1;
    const int gear = column * 2 + (gate.y < 0.50 ? 1 : 2);
    return gear <= 5 ? gear : -1;
}

void ppf_drive_shift(PPFDriveRace* race, int gear, bool clutch, bool accelerating) {
    if (!race || race->finished || !race->manual || !clutch || accelerating || gear < 0 || gear > 5) return;
    race->gear = gear;
}

static void drive_rivals(PPFDriveRace& race, const PPFDriveRace& previous, double dt) {
    const double finish = ppf_drive_length(race.stage) * race.laps;
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) {
        auto& r = race.rivals[i];
        const auto& before = previous.rivals[i];
        double ahead[3] = {180, 180, 180}, obstacle[3] = {75, 75, 75};
        bool open[3] = {true, true, true};
        const auto observe = [&](double distance, double lateral, double speed, int intent) {
            const double gap = drive_track_gap(race.stage, before.distance, distance);
            for (int lane = 0; lane < 3; ++lane) {
                if (std::abs(lateral - drive_lanes[lane]) > 0.29 && intent != lane) continue;
                if (gap >= 0 && gap < ahead[lane]) { ahead[lane] = gap; obstacle[lane] = speed; }
                if (gap > -11 && gap < 13 + before.speed * 0.31) open[lane] = false;
            }
        };
        for (int j = 0; j < PPF_DRIVE_RIVALS; ++j) {
            if (j == i) continue;
            const auto& other = previous.rivals[j];
            observe(other.distance, other.lateral, other.speed, other.lane);
        }
        observe(previous.distance, previous.lateral, previous.speed, -1);
        const auto spec = ppf_drive_spec(i % PPF_DRIVE_CARS, 0);
        const double nearTurn = ppf_drive_turn_demand(race.stage, before.distance + 12, before.speed);
        const double brakingDistance = drive_clamp(before.speed * 1.10, 26, 66);
        const double nextTurn = ppf_drive_turn_demand(race.stage, before.distance + brakingDistance, before.speed);
        const double turn = std::abs(nearTurn) >= std::abs(nextTurn) ? nearTurn : nextTurn;
        const double bend = std::abs(turn);
        const double curveSpeed = spec.top - bend * 7.5 / spec.grip;
        const double freeSpeed = drive_clamp(curveSpeed, 0, spec.top);
        r.cooldown = std::max(0.0, r.cooldown - dt);
        if (r.cooldown == 0 && ahead[r.lane] < 12 + r.speed * 0.85
                && obstacle[r.lane] < freeSpeed - 2.0) {
            int best = r.lane;
            double bestRoute = -std::numeric_limits<double>::infinity();
            for (int lane = 0; lane < 3; ++lane) {
                if (std::abs(lane - r.lane) != 1 || !open[lane] || ahead[lane] <= ahead[r.lane] + 8) continue;
                const double route = ahead[lane] + std::min(obstacle[lane], freeSpeed) * 0.35
                    + drive_lanes[lane] * turn * (3.2 + i % 3);
                if (route > bestRoute) { best = lane; bestRoute = route; }
            }
            if (best != r.lane) {
                r.lane = best;
                r.cooldown = 0.85 + (i % 4) * 0.16;
            }
        }
        double target = freeSpeed;
        for (int lane = 0; lane < 3; ++lane) {
            if (lane != r.lane && std::abs(r.lateral - drive_lanes[lane]) > 0.28) continue;
            target = std::min(target, std::max(0.0, obstacle[lane] + (ahead[lane] - 7.5 - r.speed * 0.27) * 0.91));
        }
        const double acceleration = spec.acceleration * (1 - 0.10 * bend);
        const double braking = (spec.engine_brake + before.speed * 0.085 + 9)
            * drive_clamp(spec.grip, 0.75, 1.35);
        r.speed += drive_clamp(target - r.speed, -braking * dt, acceleration * dt);
        const double laneSpeed = 0.88 * spec.grip;
        r.lateral += drive_clamp(drive_lanes[r.lane] - r.lateral, -laneSpeed * dt, laneSpeed * dt);
        r.distance += r.speed * dt;
        if (r.finishTime == 0 && before.distance < finish && r.distance >= finish) {
            r.finishTime = previous.elapsed + dt * (finish - before.distance) / (r.distance - before.distance);
        }
    }
}

static void drive_tick(PPFDriveRace* race, double steer, double throttle, double brake, bool clutch, double seconds) {
    if (!race || race->finished) return;
    const double dt = drive_clamp(seconds, 0, 0.075);
    if (dt <= 0) return;
    const double oldDistance = race->distance;
    const double oldElapsed = race->elapsed;
    const PPFDriveRace previous = *race;
    const auto spec = ppf_drive_spec(race->car, race->parts);
    race->turn += (drive_clamp(steer, -1, 1) - race->turn) * (1 - std::exp(-dt * 8));
    race->boost = std::max(0.0, race->boost - dt);
    race->impact = std::max(0.0, race->impact - dt);
    const bool offRoad = std::abs(race->lateral) > 1.02;
    const bool disconnected = race->manual && (clutch || race->gear == 0);
    const double braking = drive_clamp(brake, 0, 1);
    const double power = disconnected ? 0 : drive_clamp(throttle, 0, 1) * (1 - braking);
    const bool turbo = race->boost > 0 && power > 0;
    const double tops[] = {15, 26, 39, 51, 59};
    const double minimum[] = {0, 9, 18, 28, 39};
    const double steerDemand = ppf_drive_turn_demand(race->stage, oldDistance, race->speed);
    const int gearIndex = std::max(0, race->gear - 1);
    const double top = race->manual && gearIndex < 4 ? tops[gearIndex] * spec.gearing : spec.top;
    const double requested = power * std::min(top + (turbo ? 6 * spec.boost_strength : 0),
                                               64 + (spec.top - 59) - std::abs(steerDemand) * 6 / spec.grip);
    const double edgeSpeed = 15 + spec.recovery - 5 * std::abs(steerDemand) / 2.8;
    const double target = offRoad ? std::min(edgeSpeed, requested) : requested;
    const double torque = race->manual && race->speed < minimum[gearIndex] * spec.gearing ? 0.27 : 1;
    const double cornerLoad = std::abs(steerDemand) / 2.8;
    const double brakeGrip = drive_clamp(spec.grip, 0.75, 1.35)
        * (offRoad ? 0.60 : 1.0) * (1 - 0.28 * cornerLoad);
    const double brakingForce = 9 * brakeGrip;
    const double decel = (disconnected ? 2.5 : spec.engine_brake) + race->speed * 0.085
        + (offRoad ? 18 : 0) + braking * brakingForce;
    const double rate = target > race->speed ? (spec.acceleration + (turbo ? 6 * spec.boost_strength : 0)) * torque : decel;
    race->speed += drive_clamp(target - race->speed, -rate * dt, rate * dt);
    const double turnGrip = race->speed / (race->speed + 19);
    race->lateral = drive_clamp(race->lateral + (race->turn * 3.1 * spec.grip - steerDemand) * turnGrip * dt, -1.43, 1.43);
    race->distance = oldDistance + race->speed * dt;
    const bool warping = race->warpRemaining > 0;
    if (warping) {
        const double advance = std::min(race->warpRemaining, race->warpTotal * dt / (0.46 * spec.boost_time));
        race->distance += advance;
        race->warpRemaining -= advance;
    }
    race->elapsed = oldElapsed + dt;
    if (!race->manual) {
        race->gear = 1;
        while (race->gear < 5 && race->speed > tops[race->gear - 1] * spec.gearing - 3) race->gear++;
    }

    auto marker = ppf_drive_marker(race->stage, race->nextPickup, true);
    if (marker.prime && oldDistance <= marker.distance && race->distance >= marker.distance - 3
        && std::abs(race->lateral - marker.lateral) <= 0.27) {
        race->collected++;
        race->lastPrime = marker.prime;
        race->rewardPart = ppf_drive_bonus_part(race->stage, race->nextPickup);
        if (race->rewardPart < 0) {
            race->warpTotal = 10 + 10 * ((race->nextPickup / 4 + race->stage) % 3) + (spec.boost_strength > 1 ? 10 : 0);
            race->warpRemaining = race->warpTotal;
        }
        race->nextPickup++;
    } else if (marker.prime && race->distance > marker.distance) {
        race->nextPickup++;
    }
    drive_rivals(*race, previous, dt);
    if (race->impact == 0 && !warping) {
        for (int i = 0; i < PPF_DRIVE_RIVALS; i++) {
            const auto rival = ppf_drive_rival(race, i);
            const double previousGap = drive_track_gap(race->stage, oldDistance, previous.rivals[i].distance);
            const double gap = drive_track_gap(race->stage, race->distance, rival.distance);
            if ((std::abs(gap) < 4.2 || (std::abs(previousGap) < 20 && std::abs(gap) < 20 && previousGap * gap < 0))
                && std::abs(rival.lateral - race->lateral) < 0.26) {
                const double relativeSpeed = std::abs(race->speed - race->rivals[i].speed);
                const double severity = drive_clamp(relativeSpeed / 34, 0, 1);
                race->speed *= 1 - (0.10 + 0.34 * severity);
                race->rivals[i].speed *= 1 - (0.06 + 0.18 * severity);
                race->boost = 0;
                race->impact = 0.9;
                const double separation = 0.12 + 0.06 * severity;
                race->lateral = drive_clamp(race->lateral + (race->lateral <= rival.lateral ? -separation : separation), -1.43, 1.43);
                break;
            }
        }
    }
    const double length = ppf_drive_length(race->stage);
    const int completed = static_cast<int>(race->distance / length);
    if (completed > static_cast<int>(oldDistance / length)) {
        const double line = completed * length;
        const double crossing = oldElapsed + dt * (line - oldDistance) / (race->distance - oldDistance);
        const double lap = crossing - race->lapStarted;
        if (race->bestLap <= 0 || lap < race->bestLap) race->bestLap = lap;
        race->lapStarted = crossing;
        if (completed >= race->laps) {
            race->elapsed = crossing;
            race->distance = line;
            race->finished = 1;
        }
    }
}

void ppf_drive_step(PPFDriveRace* race, double steer, double throttle, bool clutch, double seconds) {
    ppf_drive_step_with_brake(race, steer, throttle, 0, clutch, seconds);
}

void ppf_drive_step_with_brake(PPFDriveRace* race, double steer, double throttle, double brake, bool clutch, double seconds) {
    double remaining = drive_clamp(seconds, 0, 0.5);
    while (race && !race->finished && remaining > 0) {
        const double dt = std::min(remaining, 0.05);
        drive_tick(race, steer, throttle, brake, clutch, dt);
        remaining -= dt;
    }
}

int ppf_arcade_add_score(int score, int points) {
    score = std::max(0, score);
    if (points <= 0) return score;
    const int ceiling = std::numeric_limits<int>::max();
    return score > ceiling - points ? ceiling : score + points;
}

int ppf_arcade_vehicle(int stage) {
    return stage < 0 ? 0 : (stage > 2 ? 2 : stage);
}

PPFArcadeRules ppf_arcade_rules(void) {
    return rules;
}

PPFArcadeSpawn ppf_arcade_spawn(bool flight, int score, uint32_t seed, int previous_number) {
    std::mt19937 rng(seed);
    auto draw = [&rng](int low, int high) {
        return std::uniform_int_distribution<int>(low, high)(rng);
    };
    const bool prime = draw(0, 99) < (flight ? 38 : 42);
    const int ceiling = draw(97, 150);
    std::array<int, 149> candidates{};
    int size = 0;
    for (int n = 2; n <= ceiling; ++n) {
        if (n != previous_number && ppf_is_prime_u64(n) == prime) candidates[size++] = n;
    }
    const int number = candidates[draw(0, size - 1)];
    if (flight) {
        const int sector = 1 + ppf_arcade_stage(score, true);
        const int speed = std::min(300, 82 + std::min(28, sector) * 8) + draw(0, 33);
        const int delay = std::max(360, 820 - sector * 34) + draw(0, 259);
        return {number, prime, speed, delay, draw(0, PPF_ARCADE_LANE_MAX)};
    }
    const int pace = std::max(0, std::min(430, static_cast<int>(std::max(0, score) * 0.28)));
    const int delay = std::max(920, 1380 - pace) + draw(0, 649);
    return {number, prime, 0, delay, draw(0, 2)};
}

bool ppf_arcade_collides(int first, double x1, double y1, int second, double x2, double y2) {
    if (first < PPF_ARCADE_RUNNER || first > PPF_ARCADE_SHOT ||
        second < PPF_ARCADE_RUNNER || second > PPF_ARCADE_SHOT) return false;
    const auto a = collision_boxes[first];
    const auto b = collision_boxes[second];
    return x1 + a.left < x2 + b.right && x2 + b.left < x1 + a.right
        && y1 + a.bottom < y2 + b.top && y2 + b.bottom < y1 + a.top;
}

int ppf_arcade_flight_contact(bool prime, bool shield, bool invulnerable) {
    if (prime) return PPF_ARCADE_CONTACT_RESCUE;
    if (shield) return PPF_ARCADE_CONTACT_SHIELD;
    return invulnerable ? PPF_ARCADE_CONTACT_NONE : PPF_ARCADE_CONTACT_DAMAGE;
}
