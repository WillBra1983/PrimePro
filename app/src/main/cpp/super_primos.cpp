#include <jni.h>

#include "ppf_engine.h"
#include "ppf_c_api.h"
#include <algorithm>
#include <cmath>

extern "C" JNIEXPORT jlong JNICALL Java_com_primeprofast_app_PrimeChainView_create(JNIEnv*,jclass,jint seed){return reinterpret_cast<jlong>(ppf_chain_create(uint32_t(seed)));}
extern "C" JNIEXPORT void JNICALL Java_com_primeprofast_app_PrimeChainView_release(JNIEnv*,jclass,jlong h){ppf_chain_destroy(reinterpret_cast<PPFChain*>(h));}
extern "C" JNIEXPORT void JNICALL Java_com_primeprofast_app_PrimeChainView_read(JNIEnv* env,jclass,jlong h,jlongArray out){
    if(!h||env->GetArrayLength(out)!=64)return;int64_t values[64];ppf_chain_snapshot(reinterpret_cast<PPFChain*>(h),values,64);
    jlong converted[64];for(int i=0;i<64;++i)converted[i]=jlong(values[i]);env->SetLongArrayRegion(out,0,64,converted);
}
extern "C" JNIEXPORT jboolean JNICALL Java_com_primeprofast_app_PrimeChainView_restore(JNIEnv* env,jclass,jlong h,jlongArray in){
    if(env->GetArrayLength(in)!=64)return false;jlong values[64];int64_t converted[64];env->GetLongArrayRegion(in,0,64,values);for(int i=0;i<64;++i)converted[i]=int64_t(values[i]);return ppf_chain_restore(reinterpret_cast<PPFChain*>(h),converted,64);
}
extern "C" JNIEXPORT jint JNICALL Java_com_primeprofast_app_PrimeChainView_drag(JNIEnv* env,jclass,jlong h,jintArray indices){
    int count=env->GetArrayLength(indices);if(count<2||count>20)return -1;jint path[20];int32_t converted[20];env->GetIntArrayRegion(indices,0,count,path);for(int i=0;i<count;++i)converted[i]=path[i];return ppf_chain_drag(reinterpret_cast<PPFChain*>(h),converted,count);
}
extern "C" JNIEXPORT jint JNICALL Java_com_primeprofast_app_PrimeChainView_pair(JNIEnv*,jclass,jlong h,jint a,jint b){return ppf_chain_pair(reinterpret_cast<PPFChain*>(h),a,b);}
extern "C" JNIEXPORT jboolean JNICALL Java_com_primeprofast_app_PrimeChainView_action(JNIEnv*,jclass,jlong h,jint code){return ppf_chain_action(reinterpret_cast<PPFChain*>(h),code);}

extern "C" JNIEXPORT jlong JNICALL
Java_com_primeprofast_app_ArcadeShooterView_create(JNIEnv*, jclass, jint stage, jint seed) {
    return reinterpret_cast<jlong>(ppf_shooter_create(stage, static_cast<uint32_t>(seed)));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_ArcadeShooterView_release(JNIEnv*, jclass, jlong handle) {
    ppf_shooter_destroy(reinterpret_cast<PPFShooter*>(handle));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_ArcadeShooterView_update(JNIEnv* env, jclass, jlong handle, jdouble dt, jfloatArray output) {
    if (!handle || env->GetArrayLength(output) < PPF_SHOOTER_SNAPSHOT) return;
    auto* game = reinterpret_cast<PPFShooter*>(handle);
    ppf_shooter_step(game, dt);
    float snapshot[PPF_SHOOTER_SNAPSHOT];
    ppf_shooter_snapshot(game, snapshot, PPF_SHOOTER_SNAPSHOT);
    env->SetFloatArrayRegion(output, 0, PPF_SHOOTER_SNAPSHOT, snapshot);
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_ArcadeShooterView_move(JNIEnv*, jclass, jlong handle, jfloat x, jfloat y) {
    ppf_shooter_move(reinterpret_cast<PPFShooter*>(handle), x, y);
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_ArcadeShooterView_action(JNIEnv*, jclass, jlong handle, jint code) {
    ppf_shooter_action(reinterpret_cast<PPFShooter*>(handle), code);
}

namespace {
constexpr int drive_rival_offset = 25;
constexpr int drive_state_size = drive_rival_offset + PPF_DRIVE_RIVALS * 6;
PPFDriveRace load_drive(JNIEnv* env, jdoubleArray values) {
    jdouble d[drive_state_size]{};
    env->GetDoubleArrayRegion(values, 0, drive_state_size, d);
    PPFDriveRace race{d[0], d[1], d[2], d[3], d[4], d[5], d[6], static_cast<int>(d[7]),
            static_cast<int>(d[8]), static_cast<int>(d[9]), static_cast<int>(d[10]), static_cast<int>(d[11]),
            static_cast<int>(d[13]), static_cast<int>(d[14]), static_cast<int>(d[15]),
            static_cast<int>(d[16]), static_cast<uint32_t>(d[17]), static_cast<int>(d[19]), d[20], d[21], d[23], d[24], {}};
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) {
        const auto* rival = d + drive_rival_offset + i * 6;
        race.rivals[i] = {rival[0], rival[1], rival[2], rival[3], static_cast<int>(rival[4]), rival[5]};
    }
    return race;
}

void save_drive(JNIEnv* env, jdoubleArray values, const PPFDriveRace& r) {
    jdouble data[drive_state_size] = {r.distance, r.elapsed, r.speed, r.lateral, r.turn, r.boost, r.impact,
        static_cast<double>(r.stage), static_cast<double>(r.nextPickup), static_cast<double>(r.collected),
        static_cast<double>(r.lastPrime), static_cast<double>(r.finished), static_cast<double>(ppf_drive_place(&r)),
        static_cast<double>(r.laps), static_cast<double>(r.manual), static_cast<double>(r.gear),
        static_cast<double>(r.car), static_cast<double>(r.parts), PPF_DRIVE_RIVALS + 1,
        static_cast<double>(r.rewardPart), r.warpRemaining, r.warpTotal,
        static_cast<double>(ppf_drive_current_lap(&r)), r.lapStarted, r.bestLap};
    for (int i = 0; i < PPF_DRIVE_RIVALS; ++i) {
        const auto& rival = r.rivals[i];
        auto* d = data + drive_rival_offset + i * 6;
        d[0] = rival.distance;
        d[1] = rival.speed;
        d[2] = rival.lateral;
        d[3] = rival.cooldown;
        d[4] = rival.lane;
        d[5] = rival.finishTime;
    }
    env->SetDoubleArrayRegion(values, 0, drive_state_size, data);
}
}

extern "C" JNIEXPORT jdoubleArray JNICALL
Java_com_primeprofast_app_PrimeCockpitView_start(JNIEnv* env, jclass, jint stage, jint laps, jboolean manual,
                                                 jint car, jint parts) {
    auto values = env->NewDoubleArray(drive_state_size);
    if (values) {
        auto race = ppf_drive_start(stage, laps, manual != JNI_FALSE);
        ppf_drive_equip(&race, car, static_cast<uint32_t>(parts));
        save_drive(env, values, race);
    }
    return values;
}

extern "C" JNIEXPORT jdoubleArray JNICALL
Java_com_primeprofast_app_PrimeCockpitView_spec(JNIEnv* env, jclass, jint car, jint parts) {
    const auto s = ppf_drive_spec(car, static_cast<uint32_t>(parts));
    const jdouble values[] = {s.top, s.acceleration, s.grip, s.engine_brake, s.gearing, s.boost_time, s.boost_strength, s.recovery};
    auto result = env->NewDoubleArray(8);
    if (result) env->SetDoubleArrayRegion(result, 0, 8, values);
    return result;
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_PrimeCockpitView_step(JNIEnv* env, jclass, jdoubleArray values,
                                                jdouble steer, jdouble throttle, jdouble brake, jboolean clutch, jdouble seconds) {
    auto race = load_drive(env, values);
    ppf_drive_step_with_brake(&race, steer, throttle, brake, clutch != JNI_FALSE, seconds);
    save_drive(env, values, race);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_PrimeCockpitView_shift(JNIEnv* env, jclass, jdoubleArray values,
                                                 jint gear, jboolean clutch, jboolean accelerating) {
    auto race = load_drive(env, values);
    ppf_drive_shift(&race, gear, clutch != JNI_FALSE, accelerating != JNI_FALSE);
    save_drive(env, values, race);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_PrimeCockpitView_gateAt(JNIEnv* env, jclass, jint gear, jdoubleArray handle) {
    const auto gate = ppf_drive_gate_at(gear);
    const jdouble data[] = {gate.x, gate.y};
    env->SetDoubleArrayRegion(handle, 0, 2, data);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_PrimeCockpitView_gateMove(JNIEnv* env, jclass, jdoubleArray handle, jdouble x, jdouble y) {
    jdouble data[2]{};
    env->GetDoubleArrayRegion(handle, 0, 2, data);
    const auto gate = ppf_drive_gate_move({data[0], data[1]}, x, y);
    data[0] = gate.x;
    data[1] = gate.y;
    env->SetDoubleArrayRegion(handle, 0, 2, data);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_PrimeCockpitView_gateGear(JNIEnv* env, jclass, jdoubleArray handle) {
    jdouble data[2]{};
    env->GetDoubleArrayRegion(handle, 0, 2, data);
    return ppf_drive_gate_gear({data[0], data[1]});
}

extern "C" JNIEXPORT jdouble JNICALL
Java_com_primeprofast_app_PrimeCockpitView_tilt(JNIEnv*, jclass, jdouble horizontal, jdouble neutral) {
    return ppf_drive_tilt(horizontal, neutral);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_PrimeCockpitView_project(JNIEnv* env, jclass, jdoubleArray values,
                                                   jfloatArray strips, jdoubleArray actors) {
    const auto r = load_drive(env, values);
    constexpr int rows = 66;
    jfloat road[rows * 4]{};
    const double offset = std::fmod(r.distance, 5.0);
    for (int i = 0; i < rows; i++) {
        const double z = i == 0 ? 0 : i * 5.0 - offset;
        const auto p = ppf_drive_project(&r, z, 0);
        road[4*i] = static_cast<jfloat>(p.x);
        road[4*i + 1] = static_cast<jfloat>(p.y);
        road[4*i + 2] = static_cast<jfloat>(p.scale);
        road[4*i + 3] = static_cast<jfloat>(ppf_drive_shore(r.stage, r.distance + z));
    }
    env->SetFloatArrayRegion(strips, 0, rows * 4, road);

    struct Actor { PPFDriveMarker marker; int kind, number; };
    Actor visible[32]{};
    int count = 0;
    auto add = [&](PPFDriveMarker marker, int kind, int number) {
        const double z = marker.distance - r.distance;
        if (z >= 3 && z < 320 && count < 32) visible[count++] = {marker, kind, number};
    };
    for (int i = 0; i < PPF_DRIVE_RIVALS; i++) {
        auto rival = ppf_drive_rival(&r, i);
        rival.distance = r.distance + ppf_drive_ahead(r.stage, r.distance, rival.distance);
        add(rival, 3, i);
    }
    for (int bonus = 0; bonus <= 1; bonus++) {
        const int first = bonus ? r.nextPickup : ppf_drive_first_road_marker(r.stage, r.distance);
        for (int i = first; i < first + 5; i++) {
            const auto marker = ppf_drive_marker(r.stage, i, bonus != 0);
            if (!marker.prime) continue;
            if (bonus) add(marker, ppf_drive_bonus_part(r.stage, i) < 0 ? 5 : 2, marker.prime);
            else for (int digit = 0; digit < 10; ++digit) {
                const auto glyph = ppf_drive_glyph(marker, digit);
                if (glyph.distance == 0) break;
                add({glyph.distance, marker.lateral, 0}, 1, glyph.digit);
            }
        }
    }
    std::sort(visible, visible + count, [](const Actor& a, const Actor& b) { return a.marker.distance > b.marker.distance; });
    jdouble projected[32 * 5]{};
    for (int i = 0; i < count; i++) {
        const auto& a = visible[i];
        const auto p = ppf_drive_project(&r, a.marker.distance - r.distance, a.marker.lateral);
        projected[i*5] = p.x;
        projected[i*5 + 1] = p.y;
        projected[i*5 + 2] = p.scale;
        projected[i*5 + 3] = a.kind;
        projected[i*5 + 4] = a.number;
    }
    env->SetDoubleArrayRegion(actors, 0, count * 5, projected);
    return count;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_PrimeCockpitView_projectFeature(JNIEnv* env, jclass, jdoubleArray values,
                                                          jdouble metres, jdouble lateral, jfloatArray point) {
    const auto race = load_drive(env, values);
    const auto ahead = ppf_drive_sign_ahead(race.stage, race.distance, metres);
    if (ahead == 0) return JNI_FALSE;
    const auto p = ppf_drive_project(&race, ahead, lateral);
    const jfloat result[] = {static_cast<jfloat>(p.x), static_cast<jfloat>(p.y), static_cast<jfloat>(p.scale)};
    env->SetFloatArrayRegion(point, 0, 3, result);
    return JNI_TRUE;
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_flightProjectionNativo(JNIEnv* env, jclass, jdouble x, jdouble y, jdouble z,
                                                               jdouble yaw, jdouble pitch, jfloatArray point) {
    const auto p = ppf_flight_projection(x, y, z, yaw, pitch);
    const jfloat coordinates[] = {static_cast<jfloat>(p.x), static_cast<jfloat>(p.y), static_cast<jfloat>(p.scale)};
    env->SetFloatArrayRegion(point, 0, 3, coordinates);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_flightStarsNativo(JNIEnv* env, jclass, jdouble yaw, jdouble pitch, jfloatArray points) {
    jfloat coordinates[160 * 3]{};
    for (int i = 0; i < 160; ++i) {
        const auto p = ppf_flight_star(i, yaw, pitch);
        coordinates[i * 3] = static_cast<jfloat>(p.x);
        coordinates[i * 3 + 1] = static_cast<jfloat>(p.y);
        coordinates[i * 3 + 2] = static_cast<jfloat>(p.scale);
    }
    env->SetFloatArrayRegion(points, 0, 160 * 3, coordinates);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_flightAimNativo(JNIEnv* env, jclass, jdouble x, jdouble y,
                                                        jdouble muzzle, jdouble travel, jdouble speed, jfloatArray point) {
    const auto a = ppf_flight_aim(x, y, muzzle, travel, speed);
    const jfloat value[] = {static_cast<jfloat>(a.x), static_cast<jfloat>(a.y),
                           static_cast<jfloat>(a.vx), static_cast<jfloat>(a.forward)};
    env->SetFloatArrayRegion(point, 0, 4, value);
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_flightPlanNativo(JNIEnv* env, jclass, jint sector, jint seed, jboolean commander,
    jdouble time, jdouble enemy, jdouble player, jdouble velocity, jdouble travel, jdouble threat, jfloatArray point) {
    const auto p = ppf_flight_plan(sector, seed, commander != JNI_FALSE, time, enemy, player, velocity, travel, threat);
    const jfloat plan[] = {static_cast<jfloat>(p.lateral), static_cast<jfloat>(p.lead), static_cast<jfloat>(p.interval)};
    env->SetFloatArrayRegion(point, 0, 3, plan);
}

#include <string>

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadePoints(
    JNIEnv*, jclass, jint number, jboolean prime, jboolean capture) {
    return ppf_arcade_points(number, prime, capture);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeAddScoreNativo(JNIEnv*, jclass, jint score, jint points) {
    return ppf_arcade_add_score(score, points);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeStage(JNIEnv*, jclass, jint score, jboolean flight) {
    return ppf_arcade_stage(score, flight);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadePhaseTarget(JNIEnv*, jclass, jint stage, jboolean flight) {
    return ppf_arcade_phase_target(stage, flight != JNI_FALSE);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadePhaseDuration(JNIEnv*, jclass, jboolean flight) {
    return ppf_arcade_phase_duration_ms(flight != JNI_FALSE);
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_primeprofast_app_MainActivity_arcadeBossNativo(JNIEnv* env, jclass, jint stage) {
    auto b = ppf_arcade_boss(stage);
    const jint data[] = {b.exponent, b.prefix, b.health, b.pattern};
    auto result = env->NewIntArray(4);
    if (result) env->SetIntArrayRegion(result, 0, 4, data);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeEnemyRoleNativo(JNIEnv*, jclass, jboolean prime,
    jboolean flight, jint stage, jint seed) {
    return ppf_arcade_enemy_role(prime, flight, stage, static_cast<uint32_t>(seed));
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeAddChargeNativo(JNIEnv*, jclass, jint charge, jint prime) {
    return ppf_arcade_add_charge(charge, prime);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeBossDamageNativo(JNIEnv*, jclass, jint charge) {
    return ppf_arcade_boss_damage(charge);
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_primeprofast_app_MainActivity_arcadeFlightStageNativo(JNIEnv* env, jclass, jint stage) {
    const jint data[] = {ppf_arcade_flight_duration_ms(stage), ppf_arcade_boss_scale_percent(stage),
                         ppf_arcade_boss_escorts(stage), ppf_arcade_boss_guard_cycle_ms(stage),
                         ppf_arcade_boss_guard_window_ms(stage), ppf_arcade_flight_zone(stage, false),
                         ppf_arcade_flight_zone(stage, true)};
    jintArray result = env->NewIntArray(7);
    if (result != nullptr) env->SetIntArrayRegion(result, 0, 7, data);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeFlightLootNativo(JNIEnv*, jclass, jint stage, jint destroyed) {
    return ppf_arcade_flight_loot(stage, destroyed);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeBossDropsNativo(JNIEnv*, jclass, jint before, jint after, jint maximum) {
    return ppf_arcade_boss_drops(before, after, maximum);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_arcadeShieldInterceptsNativo(JNIEnv*, jclass, jdouble dx, jdouble dy) {
    return ppf_arcade_shield_intercepts(dx, dy) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeUpgradeDamageNativo(JNIEnv*, jclass, jint charge, jint weapon) {
    return ppf_arcade_upgrade_damage(charge, weapon);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeMaxLivesNativo(JNIEnv*, jclass, jint parts) {
    return ppf_arcade_max_lives(parts);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeFlightOutcomeNativo(JNIEnv*, jclass, jint lives, jint hp) {
    return ppf_arcade_flight_outcome(lives, hp);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadePhaseOutcome(JNIEnv*, jclass, jint stage, jboolean flight,
    jint elapsed, jint points, jboolean crashed) {
    return ppf_arcade_phase_outcome(stage, flight != JNI_FALSE, elapsed, points, crashed != JNI_FALSE);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeVehicle(JNIEnv*, jclass, jint stage) {
    return ppf_arcade_vehicle(stage);
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_primeprofast_app_MainActivity_arcadeRulesNativo(JNIEnv* env, jclass) {
    const auto r = ppf_arcade_rules();
    const jint values[] = {
        r.max_frame_ms, r.spawn_start_ms, r.shot_cooldown_ms, r.shield_ms, r.hit_grace_ms,
        r.runner_x, r.floor_y, r.runner_center, r.ship_y, r.ship_margin, r.control_height,
        r.spawn_margin, r.shot_offset, r.shot_speed, r.lives, PPF_ARCADE_LANE_MAX,
        PPF_ARCADE_RUNNER, PPF_ARCADE_RUNNER_NUMBER, PPF_ARCADE_SHIP, PPF_ARCADE_SPACE_PRIME,
        PPF_ARCADE_SPACE_COMPOSITE, PPF_ARCADE_SHOT, PPF_ARCADE_CONTACT_RESCUE,
        PPF_ARCADE_CONTACT_SHIELD, PPF_ARCADE_CONTACT_DAMAGE
    };
    constexpr jsize count = sizeof(values) / sizeof(values[0]);
    jintArray result = env->NewIntArray(count);
    if (result != nullptr) env->SetIntArrayRegion(result, 0, count, values);
    return result;
}

extern "C" JNIEXPORT jintArray JNICALL
Java_com_primeprofast_app_MainActivity_arcadeSpawnNativo(
    JNIEnv* env, jclass, jboolean flight, jint score, jint seed, jint previous) {
    const auto item = ppf_arcade_spawn(flight != JNI_FALSE, score, static_cast<uint32_t>(seed), previous);
    const jint values[] = {item.number, item.prime ? 1 : 0, item.speed, item.delay_ms, item.lane};
    jintArray result = env->NewIntArray(5);
    if (result != nullptr) env->SetIntArrayRegion(result, 0, 5, values);
    return result;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_arcadeCollidesNativo(
    JNIEnv*, jclass, jint first, jdouble x1, jdouble y1, jint second, jdouble x2, jdouble y2) {
    return ppf_arcade_collides(first, x1, y1, second, x2, y2) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_arcadeFlightContactNativo(
    JNIEnv*, jclass, jboolean prime, jboolean shield, jboolean invulnerable) {
    return ppf_arcade_flight_contact(prime != JNI_FALSE, shield != JNI_FALSE, invulnerable != JNI_FALSE);
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_primeprofast_app_MainActivity_matchGroupsNativo(
    JNIEnv* env, jclass, jintArray colors, jlong occupied) {
    if (colors == nullptr || env->GetArrayLength(colors) != PPF_MATCH_CELLS) return nullptr;
    jint inputs[PPF_MATCH_CELLS];
    env->GetIntArrayRegion(colors, 0, PPF_MATCH_CELLS, inputs);
    if (env->ExceptionCheck()) return nullptr;
    uint64_t masks[PPF_MATCH_MAX_GROUPS];
    const int count = ppf_match_groups(inputs, occupied, masks);
    jlong output[PPF_MATCH_MAX_GROUPS];
    for (int i = 0; i < count; ++i) output[i] = static_cast<jlong>(masks[i]);
    jlongArray result = env->NewLongArray(count);
    if (result != nullptr && count > 0) env->SetLongArrayRegion(result, 0, count, output);
    return result;
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_primeprofast_app_MainActivity_matchResolveNativo(
    JNIEnv* env, jclass, jintArray values, jlong black, jlong group, jlong matched, jlong credited, jlong sum) {
    if (values == nullptr || env->GetArrayLength(values) != PPF_MATCH_CELLS) return nullptr;
    jint inputs[PPF_MATCH_CELLS];
    env->GetIntArrayRegion(values, 0, PPF_MATCH_CELLS, inputs);
    if (env->ExceptionCheck()) return nullptr;
    const auto entry = ppf_match_resolve(inputs, black, group, matched, credited, sum);
    const jlong output[] = {static_cast<jlong>(entry.blast_mask), static_cast<jlong>(entry.credited_mask),
                            entry.points, entry.black_value, entry.blast_kind};
    jlongArray result = env->NewLongArray(5);
    if (result != nullptr) env->SetLongArrayRegion(result, 0, 5, output);
    return result;
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_primeprofast_app_MainActivity_matchResolveGeracaoNativo(
    JNIEnv* env, jclass, jintArray colors, jlong group, jlong sum) {
    if (!colors || env->GetArrayLength(colors)!=PPF_MATCH_CELLS) return nullptr;
    jint inputs[PPF_MATCH_CELLS];env->GetIntArrayRegion(colors,0,PPF_MATCH_CELLS,inputs);
    if (env->ExceptionCheck()) return nullptr;
    const auto entry=ppf_match_resolve_generation(inputs,group,sum);
    const jlong output[]={static_cast<jlong>(entry.blast_mask),static_cast<jlong>(entry.credited_mask),entry.points,entry.black_value,entry.blast_kind,entry.output_color};
    auto result=env->NewLongArray(6);if(result)env->SetLongArrayRegion(result,0,6,output);return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchPhaseStateNativo(JNIEnv*, jclass, jlong score, jlong target, jint moves) {
    return ppf_match_phase_state(score,target,moves);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchLevelTargetNativo(JNIEnv*, jclass, jint level) {
    return ppf_match_level_target(level);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchLevelMovesNativo(JNIEnv*, jclass, jint level) {
    return ppf_match_level_moves(level);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchPercentNativo(JNIEnv*, jclass, jint score, jint target) {
    return ppf_match_percent(score, target);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchStarsNativo(JNIEnv*, jclass, jint score, jint target) {
    return ppf_match_stars(score, target);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchLevelPowersNativo(JNIEnv*, jclass, jint level) {
    return ppf_match_level_powers(level);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchVictoryRewardsNativo(JNIEnv*, jclass, jint wins) {
    return ppf_match_victory_rewards(wins);
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchDrawValueNativo(JNIEnv*, jclass, jint ticket) {
    return ppf_match_draw_value(ticket);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_matchLocalPatternNativo(
    JNIEnv* env, jclass, jintArray values, jintArray colors, jint index, jint value, jint color) {
    if (values == nullptr || colors == nullptr || env->GetArrayLength(values) != PPF_MATCH_CELLS
        || env->GetArrayLength(colors) != PPF_MATCH_CELLS) return JNI_FALSE;
    jint raw_values[PPF_MATCH_CELLS];
    jint raw_colors[PPF_MATCH_CELLS];
    env->GetIntArrayRegion(values, 0, PPF_MATCH_CELLS, raw_values);
    if (env->ExceptionCheck()) return JNI_FALSE;
    env->GetIntArrayRegion(colors, 0, PPF_MATCH_CELLS, raw_colors);
    if (env->ExceptionCheck()) return JNI_FALSE;
    return ppf_match_local_pattern(raw_values, raw_colors, index, value, color) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_matchPolishedValueNativo(
    JNIEnv*, jclass, jint value, jint color, jint delta) {
    return ppf_match_polished_value(value, color, delta);
}

namespace {
jstring copy_card_report(JNIEnv* env, const char* report) {
    if (report == nullptr) {
        jclass exception = env->FindClass("java/lang/IllegalStateException");
        if (exception != nullptr) env->ThrowNew(exception, "Falha ao preparar o resultado de primos");
        return nullptr;
    }
    jstring text = env->NewStringUTF(report);
    ppf_release_string(report);
    return text;
}
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_specialPrimesNativo(
    JNIEnv* env, jclass, jint family, jlong limit, jint count) {
    if (!ppf_special_primes_supported(family, limit, count)) return nullptr;
    return copy_card_report(env, ppf_special_primes(family, limit, count));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_shortPrimesNativo(JNIEnv* env, jclass, jint bits, jint count, jint threads) {
    return copy_card_report(env, ppf_short_primes_com_threads(bits, count, threads));
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_shortPrimeCountNativo(JNIEnv*, jclass, jint bits) {
    return ppf_short_prime_count(bits);
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_primeprofast_app_MainActivity_nextPrimeBetweenNativo(JNIEnv*, jclass, jlong lower, jlong upper) {
    return ppf_next_prime_between(lower, upper);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_ehPrimo64Nativo(JNIEnv*, jclass, jlong bits) {
    return ppf_is_prime_u64(static_cast<uint64_t>(bits)) ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_legendreReportNativo(JNIEnv* env, jclass, jstring first, jstring last) {
    if (!first || !last) return nullptr;
    const char* a = env->GetStringUTFChars(first, nullptr);
    if (!a) return nullptr;
    const char* b = env->GetStringUTFChars(last, nullptr);
    const char* report = b ? ppf_legendre_report_decimal(a, b) : nullptr;
    if (b) env->ReleaseStringUTFChars(last, b);
    env->ReleaseStringUTFChars(first, a);
    return copy_card_report(env, report);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_legendreWitnessNativo(JNIEnv* env, jclass, jstring input) {
    if (!input) return nullptr;
    const char* n = env->GetStringUTFChars(input, nullptr);
    if (!n) return nullptr;
    const char* witness = ppf_legendre_witness_decimal(n);
    env->ReleaseStringUTFChars(input, n);
    return copy_card_report(env, witness);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_primeStatsNativo(JNIEnv* env, jclass, jlong limit) {
    if (limit < 2 || limit > ppf_exact_stats_max()) return nullptr;
    return copy_card_report(env, ppf_prime_stats(limit));
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_primeApproximationNativo(JNIEnv* env, jclass, jstring limit) {
    if (!limit || env->GetStringLength(limit) > PPF_APPROXIMATION_MAX_DIGITS) return nullptr;
    const char* decimal = env->GetStringUTFChars(limit, nullptr);
    if (!decimal) return nullptr;
    const char* report = ppf_prime_approximation(decimal);
    env->ReleaseStringUTFChars(limit, decimal);
    return copy_card_report(env, report);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_mersenneReportNativo(JNIEnv* env, jclass, jint p, jboolean list) {
    if (p < 2 || (list && p > PPF_MERSENNE_LIST_MAX)) return nullptr;
    return copy_card_report(env, ppf_mersenne_report(p, list != JNI_FALSE));
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_writeMersenneDecimalNativo(JNIEnv* env, jclass, jint exponent, jstring path) {
    if (!path) return JNI_FALSE;
    const char* filename = env->GetStringUTFChars(path, nullptr);
    if (!filename) return JNI_FALSE;
    const bool ok = ppf_write_mersenne_decimal(exponent, filename);
    env->ReleaseStringUTFChars(path, filename);
    return ok ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_evaluateIntegerNativo(JNIEnv* env, jclass, jstring expression) {
    if (!expression || env->GetStringLength(expression) > 200000) return nullptr;
    const char* input = env->GetStringUTFChars(expression, nullptr);
    if (!input) return nullptr;
    char* decimal = ppf_evaluate_integer(input);
    env->ReleaseStringUTFChars(expression, input);
    if (!decimal) return nullptr;
    jstring result = env->NewStringUTF(decimal);
    ppf_free_integer(decimal);
    return result;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_factorReportNativo(JNIEnv* env, jclass, jstring number) {
    if (number == nullptr) return nullptr;
    const char* decimal = env->GetStringUTFChars(number, nullptr);
    if (decimal == nullptr) return nullptr;
    const char* report = ppf_factor_report(decimal);
    env->ReleaseStringUTFChars(number, decimal);
    return copy_card_report(env, report);
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_perfectVerifyNativo(JNIEnv* env, jclass, jstring number) {
    if (!number || env->GetStringLength(number) > 10000) return nullptr;
    const char* decimal = env->GetStringUTFChars(number, nullptr);
    if (!decimal) return nullptr;
    const char* report = ppf_perfect_verify_decimal(decimal);
    env->ReleaseStringUTFChars(number, decimal);
    return copy_card_report(env, report);
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_com_primeprofast_app_MainActivity_scanOddPerfectNativo(JNIEnv* env, jclass, jlong first, jlong last, jint attempts) {
    const auto batch = ppf_scan_odd_perfect(first, last, attempts);
    if (!batch.next) return nullptr;
    const jlong values[] = {batch.next, batch.found, batch.tested};
    auto result = env->NewLongArray(3);
    if (result) env->SetLongArrayRegion(result, 0, 3, values);
    return result;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_perfectReportNativo(JNIEnv* env, jclass, jint mode, jlong value) {
    if (mode == PPF_PERFECT_VERIFY && (value < 1 || value > ppf_perfect_verify_max())) return nullptr;
    return copy_card_report(env, ppf_perfect_report(mode, value));
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_iniciarGeracaoPrimosGigantesJob(
    JNIEnv* env, jobject /* this */, jint num_bits, jint num_primos, jint num_threads, jstring caminho_arquivo) {
    std::string caminho_out;
    if (caminho_arquivo != nullptr) {
        const char* p = env->GetStringUTFChars(caminho_arquivo, nullptr);
        if (p != nullptr) {
            caminho_out.assign(p);
            env->ReleaseStringUTFChars(caminho_arquivo, p);
        }
    }
    ppf::iniciar_geracao_primos_gigantes_job(num_bits, num_primos, num_threads, caminho_out);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_iniciarPrimosAleatoriosJob(
    JNIEnv* env, jobject, jint bits, jint quantidade, jint threads, jstring caminho) {
    if (!caminho) return JNI_FALSE;
    const char* path = env->GetStringUTFChars(caminho, nullptr);
    if (!path) return JNI_FALSE;
    const bool started = ppf_iniciar_primos_aleatorios_job_com_threads(bits, quantidade, threads, path);
    env->ReleaseStringUTFChars(caminho, path);
    return started ? JNI_TRUE : JNI_FALSE;
}

#if defined(PPF_ANDROID_DIAGNOSTIC)
extern "C" JNIEXPORT jstring JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeBuildInfo(JNIEnv* env, jclass) {
    return env->NewStringUTF("GMP Android — compilacao de diagnostico Gradle");
}
extern "C" JNIEXPORT jboolean JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeStart(JNIEnv* env, jclass, jint bits, jint count, jint threads, jstring file) {
    if (!file) return JNI_FALSE;
    const char* path = env->GetStringUTFChars(file, nullptr);
    if (!path) return JNI_FALSE;
    bool ok = ppf_iniciar_primos_aleatorios_job_com_threads(bits, count, threads, path);
    env->ReleaseStringUTFChars(file, path);
    return ok ? JNI_TRUE : JNI_FALSE;
}
extern "C" JNIEXPORT jstring JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeStatus(JNIEnv* env, jclass) {
    return env->NewStringUTF(ppf::obter_status_geracao_primos_gigantes_job().c_str());
}
extern "C" JNIEXPORT jstring JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeResult(JNIEnv* env, jclass) {
    return env->NewStringUTF(ppf::obter_resultado_geracao_primos_gigantes_job().c_str());
}
extern "C" JNIEXPORT jboolean JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeDone(JNIEnv*, jclass) {
    return ppf::geracao_primos_gigantes_job_concluido() ? JNI_TRUE : JNI_FALSE;
}
extern "C" JNIEXPORT void JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeCancel(JNIEnv*, jclass) {
    ppf::cancelar_geracao_primos_gigantes_job();
}
extern "C" JNIEXPORT jstring JNICALL Java_com_primeprofast_app_DiagnosticActivity_nativeShort(JNIEnv* env, jclass, jint bits, jint count, jint threads) {
    return copy_card_report(env, ppf_short_primes_com_threads(bits, count, threads));
}
#endif

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_obterStatusGeracaoPrimosGigantesJob(
    JNIEnv* env, jobject /* this */) {
  std::string status = ppf::obter_status_geracao_primos_gigantes_job();
  return env->NewStringUTF(status.c_str());
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_geracaoPrimosGigantesJobConcluido(
    JNIEnv* /* env */, jobject /* this */) {
  return ppf::geracao_primos_gigantes_job_concluido() ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_obterResultadoGeracaoPrimosGigantesJob(
    JNIEnv* env, jobject /* this */) {
  std::string resultado = ppf::obter_resultado_geracao_primos_gigantes_job();
  return env->NewStringUTF(resultado.c_str());
}

extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_cancelarGeracaoPrimosGigantesJob(
    JNIEnv* /* env */, jobject /* this */) {
  ppf::cancelar_geracao_primos_gigantes_job();
}

extern "C" JNIEXPORT jboolean JNICALL
Java_com_primeprofast_app_MainActivity_testarPrimalidadeGiganteNativo(
    JNIEnv* env, jobject /* this */, jstring numero, jint repeticoes) {
  if (numero == nullptr) {
    return JNI_FALSE;
  }
  const char* numero_c = env->GetStringUTFChars(numero, 0);
  if (numero_c == nullptr) {
    return JNI_FALSE;
  }
  bool eh_primo = ppf::testar_primalidade_gigante(numero_c, repeticoes);
  env->ReleaseStringUTFChars(numero, numero_c);
  return eh_primo ? JNI_TRUE : JNI_FALSE;
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_gerarPrimosGrandes(
    JNIEnv* env, jobject /* this */, jint num_bits, jint num_primos, jstring nome_arquivo, jboolean salvar_arquivo) {
  std::string nome_arquivo_str;
  if (nome_arquivo != nullptr) {
    const char* nome_arquivo_c = env->GetStringUTFChars(nome_arquivo, 0);
    if (nome_arquivo_c != nullptr) {
      nome_arquivo_str.assign(nome_arquivo_c);
      env->ReleaseStringUTFChars(nome_arquivo, nome_arquivo_c);
    }
  }
  std::string resultado = ppf::gerar_primos_grandes(
      num_bits, num_primos, nome_arquivo_str, salvar_arquivo != JNI_FALSE);
  return env->NewStringUTF(resultado.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_calcularPrimos(JNIEnv* env, jobject /* this */, jlong n) {
  std::string resultado = ppf::calcular_primos(n);
  return env->NewStringUTF(resultado.c_str());
}

extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_calcularPrimosIntervalo(JNIEnv* env, jobject /* this */, jlong lower, jlong upper) {
  if (lower < 1 || upper < lower || upper > 50000000000LL) {
    env->ThrowNew(env->FindClass("java/lang/IllegalArgumentException"), "Invalid prime interval");
    return nullptr;
  }
  try {
    const auto resultado = ppf::calcular_primos_intervalo(lower, upper);
    return env->NewStringUTF(resultado.c_str());
  } catch (...) {
    env->ThrowNew(env->FindClass("java/lang/IllegalStateException"), "Unable to generate prime interval");
    return nullptr;
  }
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_primeprofast_app_MainActivity_primeProofCreateNativo(JNIEnv*, jclass) {
    return reinterpret_cast<jlong>(ppf_prime_proof_create(15000));
}
extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_primeProofRunNativo(JNIEnv* env, jclass, jlong handle, jstring input) {
    if(!input) return -1;
    const char* s=env->GetStringUTFChars(input,nullptr);
    if(!s) return -1;
    int result=ppf_prime_proof_run(reinterpret_cast<PPFPrimeProofJob*>(handle),s);
    env->ReleaseStringUTFChars(input,s);
    return result;
}
extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_primeProofPhaseNativo(JNIEnv*,jclass,jlong h) {
    return ppf_prime_proof_phase(reinterpret_cast<PPFPrimeProofJob*>(h));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_primeProofContinueNativo(JNIEnv*,jclass,jlong h) {
    ppf_prime_proof_continue(reinterpret_cast<PPFPrimeProofJob*>(h));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_primeProofCancelNativo(JNIEnv*,jclass,jlong h) {
    ppf_prime_proof_cancel(reinterpret_cast<PPFPrimeProofJob*>(h));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_primeProofDestroyNativo(JNIEnv*,jclass,jlong h) {
    ppf_prime_proof_destroy(reinterpret_cast<PPFPrimeProofJob*>(h));
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_primeFactorRunNativo(JNIEnv* env, jclass, jlong h, jstring input) {
    if(!input) return -1;
    const char* s=env->GetStringUTFChars(input,nullptr);
    if(!s) return -1;
    int result=ppf_factor_job_run(reinterpret_cast<PPFPrimeProofJob*>(h),s,3000);
    env->ReleaseStringUTFChars(input,s);
    return result;
}
extern "C" JNIEXPORT jstring JNICALL
Java_com_primeprofast_app_MainActivity_primeFactorReportNativo(JNIEnv* env,jclass,jlong h) {
    char* report=ppf_factor_job_copy_report(reinterpret_cast<PPFPrimeProofJob*>(h));
    if(!report) return nullptr;
    jstring text=env->NewStringUTF(report);
    ppf_free_integer(report);
    return text;
}

extern "C" JNIEXPORT jlong JNICALL
Java_com_primeprofast_app_MainActivity_intervalCreateNativo(JNIEnv*,jclass) {
    return reinterpret_cast<jlong>(ppf_interval_job_create());
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_intervalCancelNativo(JNIEnv*,jclass,jlong h) {
    ppf_interval_job_cancel(reinterpret_cast<PPFIntervalJob*>(h));
}
extern "C" JNIEXPORT void JNICALL
Java_com_primeprofast_app_MainActivity_intervalDestroyNativo(JNIEnv*,jclass,jlong h) {
    ppf_interval_job_destroy(reinterpret_cast<PPFIntervalJob*>(h));
}
extern "C" JNIEXPORT jlong JNICALL
Java_com_primeprofast_app_MainActivity_intervalCountNativo(JNIEnv*,jclass,jlong h) {
    return ppf_interval_job_count(reinterpret_cast<PPFIntervalJob*>(h));
}
extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_intervalWriteNativo(JNIEnv* env,jclass,jlong h,jlong first,jlong last,jstring path) {
    if(!path)return -2;
    const char* s=env->GetStringUTFChars(path,nullptr);
    if(!s)return -1;
    int r=ppf_interval_job_write(reinterpret_cast<PPFIntervalJob*>(h),first,last,s);
    env->ReleaseStringUTFChars(path,s);return r;
}

extern "C" JNIEXPORT jint JNICALL
Java_com_primeprofast_app_MainActivity_primeProofMethodNativo(JNIEnv*,jclass,jlong h) {
    return ppf_prime_proof_method(reinterpret_cast<PPFPrimeProofJob*>(h));
}
