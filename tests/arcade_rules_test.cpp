#include "../app/src/main/cpp/ppf_c_api.h"
#include <algorithm>
#include <cassert>
#include <cmath>
#include <cstdio>
#include <initializer_list>
#include <limits>

static double correction(const PPFDriveRace& race) {
    const auto spec = ppf_drive_spec(race.car, race.parts);
    return (ppf_drive_turn_demand(race.stage, race.distance, race.speed) - race.lateral * 1.8) / (3.1 * spec.grip);
}

static void test_cockpit() {
    for (int stage = 0; stage < PPF_DRIVE_STAGES; ++stage) {
        auto race = ppf_drive_start(stage, 1, false);
        assert(race.stage == stage && ppf_drive_place(&race) == PPF_DRIVE_RIVALS + 1);
        assert(stage == 0 || ppf_drive_length(stage) > ppf_drive_length(stage - 1));
        for (bool bonus : {false, true}) {
            double previous = 0;
            for (int index = 0; index < 100; ++index) {
                auto marker = ppf_drive_marker(stage, index, bonus);
                if (!marker.prime) break;
                assert(ppf_is_prime_u64(marker.prime));
                assert(marker.distance > previous);
                if (bonus) {
                    assert(index == 0 || marker.distance - previous >= 620);
                    const auto part = ppf_drive_bonus_part(stage, index);
                    assert(part < 0 ? marker.prime >= 101 && marker.prime / 100 == marker.prime % 10
                                    : part < PPF_DRIVE_PARTS && marker.prime < 30);
                } else assert(marker.prime >= 100 && marker.lateral == 0);
                previous = marker.distance;
            }
        }
        const auto near = ppf_drive_project(&race, 12, 0);
        const auto far = ppf_drive_project(&race, 200, 0);
        assert(near.scale > far.scale && near.y > far.y);
        assert(ppf_drive_project(&race, 12, 0.6).x > near.x);
    }
    auto race = ppf_drive_start(0, 1, false);
    for (int frame = 0; frame < 150; ++frame) ppf_drive_step(&race, correction(race), 1, false, 0.02);
    assert(race.distance > 39 && race.speed > 25);
    auto brake = race;
    auto offRoad = race;
    offRoad.speed = 40;
    offRoad.lateral = 1.4;
    ppf_drive_step(&race, 0, 1, false, 0.02);
    ppf_drive_step(&brake, 0, 0, false, 0.02);
    ppf_drive_step(&offRoad, 1, 1, false, 0.02);
    assert(brake.speed < race.speed && offRoad.speed < 40 && offRoad.lateral <= 1.43);

    auto painted = ppf_drive_marker(0, 0, false);
    race.distance = painted.distance - 1;
    race.lateral = painted.lateral;
    race.speed = 50;
    ppf_drive_step(&race, 0, 1, false, 0.04);
    assert(race.distance > painted.distance && race.collected == 0 && race.boost == 0);
    const auto bonus = ppf_drive_marker(0, 0, true);
    race.distance = bonus.distance - 1;
    auto missed = race;
    missed.lateral = -bonus.lateral;
    ppf_drive_step(&missed, 0, 1, false, 0.04);
    assert(missed.collected == 0 && missed.nextPickup == 1);
    race.lateral = bonus.lateral;
    ppf_drive_step(&race, 0, 1, false, 0.04);
    assert(race.collected == 1 && race.lastPrime == bonus.prime && race.rewardPart == 1 && race.warpRemaining == 0);
    ppf_drive_step(&race, 0, 1, false, 0.04);
    assert(race.collected == 1 && race.nextPickup == 1);

    auto collision = ppf_drive_start(0, 1, false);
    const auto rival = ppf_drive_rival(&collision, 0);
    collision.distance = rival.distance - 3;
    collision.lateral = rival.lateral;
    collision.speed = 40;
    ppf_drive_step(&collision, 0, 1, false, 0.02);
    assert(collision.impact > 0 && collision.speed < 40);

    race.elapsed = 59.98;
    race.distance = ppf_drive_length(race.stage) - 0.25;
    ppf_drive_step(&race, 0, 1, false, 0.05);
    assert(race.finished && race.distance == ppf_drive_length(race.stage));
    assert(race.elapsed > 59.98 && race.elapsed < 60.03);
    const auto time = race.elapsed;
    ppf_drive_step(&race, 1, 1, false, 0.05);
    assert(race.elapsed == time);
}

static void test_road_rewards() {
    const PPFDriveMarker sign{92, 0, 104729};
    constexpr int digits[] = {1, 0, 4, 7, 2, 9};
    for (int i = 0; i < 6; ++i) {
        const auto glyph = ppf_drive_glyph(sign, i);
        assert(glyph.distance == 92 + i * 7 && glyph.digit == digits[i]);
    }
    assert(ppf_drive_glyph(sign, 6).distance == 0);
    for (int stage : {0, 1, 2}) for (bool upgrade : {false, true}) {
        auto race = ppf_drive_start(stage, 1, false);
        if (upgrade) ppf_drive_equip(&race, 0, 1u << 5);
        const auto marker = ppf_drive_marker(stage, 1, true);
        race.nextPickup = 1;
        race.distance = marker.distance - 1;
        race.speed = 45;
        race.lateral = marker.lateral;
        ppf_drive_step(&race, 0, 1, false, 0.04);
        const double total = 10 + stage * 10 + (upgrade ? 10 : 0);
        assert(race.collected == 1 && race.rewardPart == -1 && race.warpRemaining > 0 && race.warpTotal == total);
        auto ordinary = race;
        ordinary.warpRemaining = 0;
        ordinary.lateral = race.lateral = 0;
        while (race.warpRemaining > 0) {
            ppf_drive_step(&race, correction(race), 0, false, 0.02);
            ppf_drive_step(&ordinary, correction(ordinary), 0, false, 0.02);
        }
        assert(std::abs(race.distance - ordinary.distance - total) < 1e-7);
    }
}

static void test_sponsor_projection() {
    auto race = ppf_drive_start(0, 1, false);
    assert(ppf_drive_sign_ahead(0, 0, 164) == 164);
    assert(ppf_drive_sign_ahead(0, 100, 164) == 64);
    assert(ppf_drive_sign_ahead(0, 162, 164) == 0);
    assert(ppf_drive_sign_ahead(0, 280, 164) == 0);
    const double cycle = ppf_drive_length(0);
    assert(ppf_drive_sign_ahead(0, cycle + 100, 164) == 64);
    assert(ppf_drive_sign_ahead(0, 0, cycle) == 0);
    const auto centre = ppf_drive_project(&race, 100, 0);
    const auto left = ppf_drive_project(&race, 100, -1.36);
    const auto right = ppf_drive_project(&race, 100, 1.36);
    assert(left.x < centre.x && right.x > centre.x);
}

static void test_coastal_scenery() {
    for (int stage = 0; stage < PPF_DRIVE_STAGES; ++stage) {
        const double length = ppf_drive_length(stage);
        if (stage != 0 && stage != 4) {
            assert(ppf_drive_shore(stage, length / 2) == 0);
            continue;
        }
        auto race = ppf_drive_start(stage, 1, false);
        const auto coast_at = [&](double ahead) {
            return ppf_drive_project(&race, ahead, ppf_drive_shore(stage, race.distance + ahead));
        };
        const auto distantCoast = coast_at(42);
        assert(distantCoast.x > 1);
        race.distance = length * 0.45;
        const auto visibleCoast = coast_at(42);
        assert(visibleCoast.x > 0.5 && visibleCoast.x < 1);
        assert(visibleCoast.y > coast_at(100).y);
        assert(ppf_drive_shore(stage, 0) > ppf_drive_shore(stage, race.distance) + 10);
        if (stage == 0) {
            assert(ppf_drive_shore(stage, length) > ppf_drive_shore(stage, race.distance) + 4);
        }
        for (double distance = 0; distance < length; distance += 5) {
            const double shore = ppf_drive_shore(stage, distance);
            assert(shore > 1.43);
            assert(std::abs(ppf_drive_shore(stage, distance + 5) - shore) < 0.3);
        }
    }
}

static void test_race_controls() {
    auto idle = ppf_drive_start(0, 1, false);
    idle.boost = 2;
    for (int frame = 0; frame < 100; ++frame) ppf_drive_step(&idle, 0, 0, false, 0.02);
    assert(idle.distance == 0 && idle.speed == 0);
    auto full = ppf_drive_start(0, 1, false);
    auto half = full;
    for (int frame = 0; frame < 200; ++frame) {
        ppf_drive_step(&full, correction(full), 1, false, 0.02);
        ppf_drive_step(&half, correction(half), 0.5, false, 0.02);
    }
    assert(half.speed > 20 && full.speed > half.speed);
    auto lower = half;
    ppf_drive_step(&lower, 0, 0.20, false, 0.02);
    assert(lower.speed < half.speed);
    for (int frame = 0; frame < 700; ++frame) ppf_drive_step(&full, 0, 0, false, 0.02);
    assert(full.speed == 0);
    full.boost = 2;
    full.lateral = 1.2;
    ppf_drive_step(&full, 0, 0, false, 0.02);
    assert(full.speed == 0);

    assert(ppf_drive_tilt(0.25, 0.25) == 0);
    assert(ppf_drive_tilt(0.02, 0) == 0);
    const double right = ppf_drive_tilt(0.20, 0);
    const double left = ppf_drive_tilt(-0.20, 0);
    assert(right > 0 && right < 1 && left == -right);
    assert(ppf_drive_tilt(2, 0) == 1 && ppf_drive_tilt(-2, 0) == -1);
    auto rightCar = ppf_drive_start(0, 1, false), leftCar = rightCar;
    for (int frame = 0; frame < 55; ++frame) {
        ppf_drive_step(&rightCar, right, 0.5, false, 0.02);
        ppf_drive_step(&leftCar, left, 0.5, false, 0.02);
    }
    assert(rightCar.lateral > 0 && leftCar.lateral < 0);
}

static void test_lapped_racing() {
    for (int stage = 0; stage < PPF_DRIVE_STAGES; ++stage) {
        for (int laps : {1, 3}) {
            auto neutral = ppf_drive_start(stage, laps, false);
            auto guided = neutral;
            bool wentOffRoad = false;
            int lane = 1;
            constexpr double lanes[] = {-0.57, 0, 0.57};
            for (int frame = 0; frame < 70000 && (!neutral.finished || !guided.finished); ++frame) {
                double gap[] = {100, 100, 100};
                bool clear[] = {true, true, true};
                for (const auto& rival : guided.rivals) {
                    const double delta = std::remainder(rival.distance - guided.distance, ppf_drive_length(stage));
                    for (int n = 0; n < 3; ++n) {
                        if (std::abs(rival.lateral - lanes[n]) > 0.31 && rival.lane != n) continue;
                        if (delta >= 0) gap[n] = std::min(gap[n], delta);
                        if (delta > -7 && delta < 12) clear[n] = false;
                    }
                }
                if (gap[lane] < 32 && std::abs(guided.lateral - lanes[lane]) < 0.18) {
                    int next = lane;
                    for (int n = 0; n < 3; ++n) {
                        if (std::abs(n - lane) == 1 && clear[n] && gap[n] > gap[next] + 12) next = n;
                    }
                    lane = next;
                }
                ppf_drive_step(&neutral, 0, 1, false, 0.025);
                ppf_drive_step(&guided, correction(guided) + lanes[lane] * 1.8 / 3.1, 1, false, 0.025);
                wentOffRoad |= std::abs(neutral.lateral) > 1.02;
            }
            assert(guided.finished && neutral.finished && guided.distance == laps * ppf_drive_length(stage));
            assert(guided.bestLap > 0 && neutral.bestLap > 0);
            assert(wentOffRoad && ppf_drive_place(&neutral) > 1);
            if (neutral.elapsed <= guided.elapsed * 1.35 || ppf_drive_place(&guided) >= ppf_drive_place(&neutral)) {
                std::fprintf(stderr, "Track %d, %d laps: guided %.1fs / place %d, neutral %.1fs / place %d\n",
                             stage, laps, guided.elapsed, ppf_drive_place(&guided), neutral.elapsed, ppf_drive_place(&neutral));
                assert(false);
            }
        }
    }
    auto manual = ppf_drive_start(0, 1, true);
    ppf_drive_shift(&manual, 2, false, false);
    ppf_drive_shift(&manual, 2, true, true);
    assert(manual.gear == 1);
    ppf_drive_shift(&manual, 2, true, false);
    assert(manual.gear == 2);
    ppf_drive_shift(&manual, 6, true, false);
    ppf_drive_shift(&manual, -1, true, false);
    assert(manual.gear == 2);
    ppf_drive_step(&manual, 0, 1, true, 0.05);
    assert(manual.speed == 0);
    ppf_drive_shift(&manual, 0, true, false);
    ppf_drive_step(&manual, 0, 1, false, 0.05);
    assert(manual.gear == 0 && manual.speed == 0);
    auto automatic = ppf_drive_start(0, 1, false);
    ppf_drive_shift(&automatic, 2, true, false);
    assert(automatic.gear == 1);
    ppf_drive_step(&automatic, 0, 0, false, 0.32);
    assert(std::abs(automatic.elapsed - 0.32) < 1e-9);
}

static void test_circuit_and_space_camera() {
    auto race = ppf_drive_start(0, 2, false);
    const double lap = ppf_drive_length(0);
    assert(ppf_drive_ahead(0, lap - 30, 12) == 42);
    assert(ppf_drive_ahead(0, lap + 19, 36) == 17);
    assert(ppf_drive_sign_ahead(0, lap - 15, 0) == 15);
    assert(ppf_drive_first_road_marker(0, lap) > 0);
    const auto lineMarker = ppf_drive_marker(0, ppf_drive_first_road_marker(0, lap), false);
    assert(lineMarker.distance == lap + 92 && lineMarker.prime == ppf_drive_marker(0, 0, false).prime);
    assert(std::abs(ppf_drive_curve(0, 41) - ppf_drive_curve(0, lap + 41)) < 1e-10);
    race.distance = lap - 0.5;
    race.elapsed = 49;
    race.speed = 40;
    race.rivals[0].distance = lap + 12;
    const double previousRivalDistance = race.rivals[0].distance;
    ppf_drive_step(&race, 0, 1, false, 0.03);
    assert(!race.finished && ppf_drive_current_lap(&race) == 2 && race.bestLap > 49);
    assert(race.rivals[0].distance >= previousRivalDistance);
    race.distance = lap * 2 - 0.5;
    race.elapsed = race.lapStarted + 43;
    race.rivals[0].finishTime = race.elapsed - 2;
    ppf_drive_step(&race, 0, 1, false, 0.03);
    assert(race.finished && ppf_drive_place(&race) == 2);
    assert(race.bestLap > 43 && race.bestLap < 43.03);

    const auto far = ppf_flight_projection(0.6, 0.23, 3.2, 0, 0);
    const auto near = ppf_flight_projection(0.6, 0.23, 0.85, 0, 0);
    assert(near.scale > far.scale * 3 && near.x > far.x && near.y > far.y);
    constexpr double pi = 3.141592653589793;
    assert(ppf_flight_projection(0, 0, 1, pi, 0).scale == 0);
    const auto behind = ppf_flight_projection(0, 0, -1, pi, 0);
    assert(behind.scale > 0 && std::abs(behind.x) < 1e-9);
    const auto centredPlanet = ppf_flight_projection(1.30, -0.18, 1.65, std::atan2(1.30, 1.65), 0);
    assert(centredPlanet.scale > 0 && std::abs(centredPlanet.x) < 1e-9);
}

static void test_flight_aim_and_tactics() {
    constexpr double gap = 0.06, travel = 0.55, speed = 450;
    for (const double x : {-0.92, -0.45, -0.10, 0.0, 0.18, 0.45, 0.92}) {
        for (const double y : {0.01, 0.095, 0.22}) {
            const auto aim = ppf_flight_aim(x, y, gap, travel, speed);
            const double z = 0.23 / aim.y;
            assert(aim.forward > 0);
            const double time = (z - (0.85 + gap * 3.2)) / (3.2 * aim.forward);
            const auto hit = ppf_flight_projection(aim.vx * time * 0.85, 0.23, z, 0, 0);
            assert(std::abs(hit.x - aim.x) < 1e-9 && std::abs(hit.y - aim.y) < 1e-9);
            assert(std::abs(std::hypot(aim.vx, aim.forward) - speed) < 1e-9);
            assert(std::abs(aim.x - x) < 1e-9);
            assert(time * aim.forward <= travel + 1e-9);
            if (x != 0) assert(aim.x * x > 0);
        }
    }
    const double noThreat = std::numeric_limits<double>::quiet_NaN();
    const auto plan = [&](int sector, int seed, bool boss, double velocity, double threat, double enemy = 0.50) {
        return ppf_flight_plan(sector, seed, boss, 1.5, enemy, 0.50, velocity, 0.55, threat);
    };
    assert(plan(30, 42, false, 0.4, noThreat).lead > 0.50);
    assert(plan(30, 42, false, -0.4, noThreat).lead < 0.50);
    assert(plan(30, 42, false, 0, 0.025).lateral < 0);
    assert(plan(30, 42, false, 0, -0.025).lateral > 0);
    assert(plan(30, 42, true, 0, -0.025, 0.83).lateral < 0);
    assert(plan(51, 42, true, 0, noThreat).interval < plan(0, 42, true, 0, noThreat).interval);
    assert(plan(30, 1, false, 0, noThreat).lateral != plan(30, 42, false, 0, noThreat).lateral);
}

static void test_gear_gate() {
    for (int gear = 0; gear <= 5; ++gear) assert(ppf_drive_gate_gear(ppf_drive_gate_at(gear)) == gear);
    auto gate = ppf_drive_gate_at(1);
    gate = ppf_drive_gate_move(gate, 0.50, 0.18);
    assert(ppf_drive_gate_gear(gate) == 1);
    gate = ppf_drive_gate_move(gate, 0.50, 0.82);
    assert(ppf_drive_gate_gear(gate) == 0 && gate.x == 0.18);
    gate = ppf_drive_gate_move(gate, 0.50, 0.82);
    assert(ppf_drive_gate_gear(gate) == 0);
    gate = ppf_drive_gate_move(gate, 0.50, 0.50);
    gate = ppf_drive_gate_move(gate, 0.50, 0.36);
    assert(ppf_drive_gate_gear(gate) == -1);
    gate = ppf_drive_gate_move(gate, 0.50, 0.18);
    assert(ppf_drive_gate_gear(gate) == 3);
    assert(ppf_drive_gate_gear(ppf_drive_gate_move(gate, 0.50, 0.82)) == 4);
    gate = ppf_drive_gate_at(5);
    gate = ppf_drive_gate_move(gate, 0.82, 0.82);
    assert(ppf_drive_gate_gear(gate) == 0);
    assert(ppf_drive_gate_gear(ppf_drive_gate_move(gate, 0.82, 0.82)) == 0);
}

static void test_grid_and_garage() {
    auto grid = ppf_drive_start(1, 1, false);
    assert(PPF_DRIVE_RIVALS == 7);
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) {
        const auto marker = ppf_drive_rival(&grid, i);
        for (int j = 0; j < i; ++j) {
            const auto other = ppf_drive_rival(&grid, j);
            assert(other.distance != marker.distance || other.lateral != marker.lateral);
        }
    }

    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) grid.rivals[i].distance = 500 + i * 65;
    grid.rivals[0] = {50, 30, -0.57, 0, 0};
    auto blocked = grid;
    blocked.distance = 69;
    blocked.lateral = -0.57;
    ppf_drive_step(&grid, 0, 0, false, 0.05);
    ppf_drive_step(&blocked, 0, 0, false, 0.05);
    assert(grid.rivals[0].lane == 0 && blocked.rivals[0].lane == 1);
    assert(blocked.rivals[0].speed < grid.rivals[0].speed);

    const auto base = ppf_drive_spec(0, 0);
    assert(ppf_drive_spec(1, 0).grip > base.grip && ppf_drive_spec(2, 0).top > base.top);
    assert(ppf_drive_spec(0, 1).acceleration > base.acceleration);
    assert(ppf_drive_spec(0, 2).grip > base.grip);
    assert(ppf_drive_spec(0, 4).engine_brake > base.engine_brake);
    assert(ppf_drive_spec(0, 8).gearing < base.gearing && ppf_drive_spec(0, 8).top < base.top);
    assert(ppf_drive_spec(0, 16).engine_brake > base.engine_brake);
    assert(ppf_drive_spec(0, 32).boost_strength > base.boost_strength && ppf_drive_spec(0, 32).boost_time > base.boost_time);
    assert(ppf_drive_spec(0, 64).recovery > base.recovery);
    assert(ppf_drive_spec(0, 128).grip > base.grip && ppf_drive_spec(0, 128).top < base.top);
    auto stock = ppf_drive_start(0, 1, false);
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) stock.rivals[i].distance = 600 + i * 70;
    auto tuned = stock;
    ppf_drive_equip(&tuned, 0, 1 | 2 | 16);
    for (int frame = 0; frame < 145; ++frame) {
        ppf_drive_step(&stock, correction(stock), 1, false, 0.02);
        ppf_drive_step(&tuned, correction(tuned), 1, false, 0.02);
    }
    assert(tuned.speed > stock.speed * 1.15 && tuned.distance > stock.distance * 1.15);
    ppf_drive_equip(&tuned, 2, 0);
    assert(tuned.car == 0 && tuned.parts == (1 | 2 | 16));
    stock.speed = tuned.speed = 27;
    ppf_drive_step(&stock, correction(stock), 0, false, 0.05);
    ppf_drive_step(&tuned, correction(tuned), 0, false, 0.05);
    assert(tuned.speed < stock.speed);
}

int main() {
    test_cockpit();
    test_road_rewards();
    test_sponsor_projection();
    test_coastal_scenery();
    test_race_controls();
    test_lapped_racing();
    test_circuit_and_space_camera();
    test_flight_aim_and_tactics();
    test_gear_gate();
    test_grid_and_garage();
    assert(ppf_arcade_points(12, false, false) + ppf_arcade_points(7, true, true) == 19);
    assert(ppf_arcade_points(13, true, false) == 0);
    assert(ppf_arcade_points(24, false, true) == 0);
    assert(ppf_arcade_points(1, false, false) == 0);
    assert(ppf_arcade_stage(449, false) == 0);
    assert(ppf_arcade_stage(450, false) == 1);
    assert(ppf_arcade_stage(900, false) == 2);
    assert(ppf_arcade_stage(599, true) == 0);
    assert(ppf_arcade_stage(600, true) == 1);
    assert(ppf_arcade_stage(1200, true) == 2);
    assert(ppf_arcade_phase_target(0, false) == 450);
    assert(ppf_arcade_phase_target(1, false) == 485);
    assert(ppf_arcade_phase_target(0, true) == 600);
    assert(ppf_arcade_phase_target(1, true) == 645);
    assert(ppf_arcade_phase_target(-1, true) == 0);
    assert(ppf_arcade_phase_target(std::numeric_limits<int>::max(), false) == 870);
    assert(ppf_arcade_phase_duration_ms(false) == 40000);
    assert(ppf_arcade_phase_duration_ms(true) == 50000);
    const int total = ppf_arcade_add_score(449, 17);
    assert(total == 466 && total >= ppf_arcade_phase_target(0, false));
    assert(ppf_arcade_phase_outcome(0, false, 15000, total, false) == PPF_ARCADE_PHASE_RUNNING);
    assert(ppf_arcade_phase_outcome(0, false, 39999, 1200, false) == PPF_ARCADE_PHASE_RUNNING);
    assert(ppf_arcade_phase_outcome(0, false, 40000, 1200, false) == PPF_ARCADE_PHASE_PASSED);
    assert(ppf_arcade_phase_outcome(0, false, 40000, 449, false) == PPF_ARCADE_PHASE_BELOW_TARGET);
    assert(ppf_arcade_phase_outcome(0, false, 40000, 450, false) == PPF_ARCADE_PHASE_PASSED);
    assert(ppf_arcade_phase_outcome(0, true, 49999, 1800, false) == PPF_ARCADE_PHASE_RUNNING);
    assert(ppf_arcade_phase_outcome(0, true, 50000, 600, false) == PPF_ARCADE_PHASE_PASSED);
    assert(ppf_arcade_phase_outcome(0, true, 30000, 700, true) == PPF_ARCADE_PHASE_CRASHED);
    assert(ppf_arcade_vehicle(0) == 0);
    assert(ppf_arcade_vehicle(1) == 1);
    assert(ppf_arcade_vehicle(ppf_arcade_stage(6000, true)) == 2);

    const auto rules = ppf_arcade_rules();
    assert(rules.spawn_start_ms == 1200 && rules.max_frame_ms == 33);
    assert(rules.lives == 3 && rules.shield_ms == 2500 && rules.hit_grace_ms == 800);
    assert(rules.ship_y - rules.control_height > 40);
    assert(ppf_arcade_add_score(500, -20) == 500);
    assert(ppf_arcade_add_score(std::numeric_limits<int>::max() - 10, 149)
        == std::numeric_limits<int>::max());
    assert(ppf_arcade_collides(PPF_ARCADE_SHIP, 100, rules.ship_y,
        PPF_ARCADE_SPACE_PRIME, 100, rules.ship_y));
    assert(!ppf_arcade_collides(PPF_ARCADE_SHIP, 100, rules.ship_y,
        PPF_ARCADE_SPACE_COMPOSITE, 160, rules.ship_y));
    assert(ppf_arcade_collides(PPF_ARCADE_SHOT, 100, 140,
        PPF_ARCADE_SPACE_COMPOSITE, 100, 171));
    assert(ppf_arcade_flight_contact(true, true, true) == PPF_ARCADE_CONTACT_RESCUE);
    assert(ppf_arcade_flight_contact(false, true, false) == PPF_ARCADE_CONTACT_SHIELD);
    assert(ppf_arcade_flight_contact(false, false, true) == PPF_ARCADE_CONTACT_NONE);
    assert(ppf_arcade_flight_contact(false, false, false) == PPF_ARCADE_CONTACT_DAMAGE);

    assert(PPF_ARCADE_CAMPAIGN_STAGES == 52);
    assert(ppf_arcade_boss(-1).health == 0);
    assert(ppf_arcade_boss(PPF_ARCADE_CAMPAIGN_STAGES).health == 0);
    assert(ppf_arcade_boss(0).exponent == 2 && ppf_arcade_boss(0).prefix == 3);
    assert(ppf_arcade_boss(4).exponent == 13 && ppf_arcade_boss(4).prefix == 819);
    assert(ppf_arcade_boss(50).exponent == 82589933);
    assert(ppf_arcade_boss(51).exponent == 136279841);
    for (int stage = 0; stage < PPF_ARCADE_CAMPAIGN_STAGES; ++stage) {
        const auto boss = ppf_arcade_boss(stage);
        assert(boss.health >= 112 && boss.pattern >= 0 && boss.pattern < 3);
        assert(stage < 4 || (boss.prefix >= 100 && boss.prefix <= 999));
        if (stage > 0) assert(boss.health > ppf_arcade_boss(stage - 1).health);
        for (uint32_t seed = 0; seed < 300; ++seed) {
            assert(ppf_arcade_enemy_role(true, true, stage, seed) == PPF_ARCADE_REGULAR);
            assert(ppf_arcade_enemy_role(true, false, stage, seed) == PPF_ARCADE_REGULAR);
            assert(ppf_arcade_enemy_role(false, false, stage, seed) != PPF_ARCADE_REPAIR);
        }
    }
    assert(ppf_arcade_enemy_role(false, true, 0, 0) == PPF_ARCADE_ARMED);
    assert(ppf_arcade_enemy_role(false, true, 0, 1) == PPF_ARCADE_ARMED);
    assert(ppf_arcade_enemy_role(false, false, 0, 99) == PPF_ARCADE_REGULAR);
    assert(ppf_arcade_add_charge(0, 2) == 1 && ppf_arcade_add_charge(0, 67) == 16);
    assert(ppf_arcade_add_charge(98, 19) == 100 && ppf_arcade_add_charge(100, 19) == 100);
    assert(ppf_arcade_boss_damage(0) == 8 && ppf_arcade_boss_damage(100) == 16);
    assert(ppf_arcade_flight_outcome(3, -1) == PPF_ARCADE_PHASE_RUNNING);
    assert(ppf_arcade_flight_outcome(1, 1) == PPF_ARCADE_PHASE_RUNNING);
    assert(ppf_arcade_flight_outcome(1, 0) == PPF_ARCADE_PHASE_PASSED);
    assert(ppf_arcade_flight_outcome(0, 0) == PPF_ARCADE_PHASE_CRASHED);
    assert(ppf_arcade_flight_duration_ms(0) == 50000);
    assert(ppf_arcade_flight_duration_ms(51) == 131600);
    assert(ppf_arcade_boss_scale_percent(0) == 100);
    assert(ppf_arcade_boss_scale_percent(50) == 165);
    assert(ppf_arcade_boss_escorts(0) == 0 && ppf_arcade_boss_escorts(1) == 1);
    assert(ppf_arcade_boss_escorts(50) == 3);
    assert(ppf_arcade_flight_loot(0, 0) == PPF_ARCADE_LOOT_NONE);
    assert(ppf_arcade_flight_loot(0, 2) == PPF_ARCADE_LOOT_LIFE);
    assert(ppf_arcade_flight_loot(0, 4) == PPF_ARCADE_LOOT_PART);
    assert(ppf_arcade_flight_loot(0, 5) == PPF_ARCADE_LOOT_WEAPON);
    assert(ppf_arcade_flight_loot(12, 9) == PPF_ARCADE_LOOT_LIFE);
    assert(ppf_arcade_upgrade_damage(100, 12) == 40);
    assert(ppf_arcade_max_lives(0) == 5 && ppf_arcade_max_lives(12) == 9);
    assert(ppf_arcade_boss(0).health == 175);
    const int window = ppf_arcade_boss_guard_window_ms(0);
    const int cycle = ppf_arcade_boss_guard_cycle_ms(0);
    assert(ppf_arcade_boss_guarded(0, 0, false));
    assert(!ppf_arcade_boss_guarded(0, window, false));
    assert(ppf_arcade_boss_guarded(0, window, true));
    assert(ppf_arcade_boss_guarded(0, cycle, false));
    assert(ppf_arcade_flight_zone(0, false) != ppf_arcade_flight_zone(0, true));
    assert(ppf_arcade_flight_zone(50, false) == 4 && ppf_arcade_flight_zone(50, true) == 4);
    assert(ppf_arcade_flight_zone(51, false) != ppf_arcade_flight_zone(51, true));
    assert(ppf_arcade_shield_intercepts(45, 0));
    assert(ppf_arcade_shield_intercepts(0, PPF_ARCADE_SHIELD_INTERCEPT));
    assert(!ppf_arcade_shield_intercepts(45, 45));
    assert(!ppf_arcade_shield_intercepts(0, 55));
    assert(ppf_arcade_boss_drops(76, 75, 100) == 1);
    assert(ppf_arcade_boss_drops(75, 51, 100) == 0);
    assert(ppf_arcade_boss_drops(52, 48, 100) == 2);
    assert(ppf_arcade_boss_drops(28, 20, 100) == 4);
    assert(ppf_arcade_boss_drops(78, 24, 100) == 7);
    assert(ppf_arcade_boss_drops(26, 0, 100) == 0);

    for (const bool flight : {false, true}) {
        int previous = 0;
        bool saw_prime = false, saw_composite = false;
        unsigned lanes = 0;
        for (uint32_t seed = 0; seed < 256; ++seed) {
            const auto spawn = ppf_arcade_spawn(flight, 0, seed, previous);
            assert(spawn.number >= 2 && spawn.number <= 150 && spawn.number != previous);
            assert(spawn.prime == ppf_is_prime_u64(spawn.number));
            assert(spawn.lane >= 0 && spawn.lane <= PPF_ARCADE_LANE_MAX);
            if (flight) {
                assert(spawn.speed >= 90 && spawn.speed <= 123);
                assert(spawn.delay_ms >= 786 && spawn.delay_ms <= 1045);
                const auto fast = ppf_arcade_spawn(true, std::numeric_limits<int>::max(), seed, spawn.number);
                assert(fast.number != spawn.number && fast.speed <= 333);
                assert(fast.delay_ms >= 360 && fast.delay_ms <= 619);
            } else {
                assert(spawn.lane >= 0 && spawn.lane < 3);
                lanes |= 1u << spawn.lane;
                assert(spawn.delay_ms >= 1380 && spawn.delay_ms <= 2029);
            }
            saw_prime |= spawn.prime;
            saw_composite |= !spawn.prime;
            previous = spawn.number;
        }
        assert(saw_prime && saw_composite);
        if (!flight) assert(lanes == 7);
    }
}
