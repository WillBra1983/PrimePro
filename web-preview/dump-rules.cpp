#include "ppf_c_api.h"

#include <iostream>

int main() {
    const auto r = ppf_arcade_rules();
    std::cout << "{\"duration\":" << ppf_arcade_phase_duration_ms(true)
        << ",\"frame\":" << r.max_frame_ms << ",\"firstSpawn\":" << r.spawn_start_ms
        << ",\"cooldown\":" << r.shot_cooldown_ms << ",\"shield\":" << r.shield_ms
        << ",\"pickupShield\":" << PPF_ARCADE_PICKUP_SHIELD_MS
        << ",\"shieldIntercept\":" << PPF_ARCADE_SHIELD_INTERCEPT
        << ",\"grace\":" << r.hit_grace_ms << ",\"shipY\":" << r.ship_y
        << ",\"margin\":" << r.ship_margin << ",\"controls\":" << r.control_height
        << ",\"shotOffset\":" << r.shot_offset << ",\"shotSpeed\":" << r.shot_speed
        << ",\"spawnMargin\":" << r.spawn_margin << ",\"lives\":" << r.lives
        << ",\"laneMax\":" << PPF_ARCADE_LANE_MAX << ",\"bosses\":[";
    for (int i = 0; i < PPF_ARCADE_CAMPAIGN_STAGES; ++i) {
        const auto b = ppf_arcade_boss(i);
        std::cout << (i ? "," : "") << '[' << b.prefix << ',' << b.health << ',' << b.pattern << ']';
    }
    std::cout << "],\"damage\":[";
    for (int i = 0; i <= 100; ++i) std::cout << (i ? "," : "") << ppf_arcade_boss_damage(i);
    std::cout << "],\"charge\":[";
    for (int i = 0; i <= 150; ++i) std::cout << (i ? "," : "") << ppf_arcade_add_charge(0, i);
    std::cout << "],\"missions\":[";
    for (int stage = 0; stage < PPF_ARCADE_CAMPAIGN_STAGES; ++stage) {
        std::cout << (stage ? ",[" : "[") << ppf_arcade_flight_duration_ms(stage) << ','
            << ppf_arcade_boss_scale_percent(stage) << ',' << ppf_arcade_boss_escorts(stage) << ','
            << ppf_arcade_boss_guard_cycle_ms(stage) << ',' << ppf_arcade_boss_guard_window_ms(stage) << ','
            << ppf_arcade_flight_zone(stage, false) << ',' << ppf_arcade_flight_zone(stage, true) << ']';
    }
    std::cout << "],\"bossDrops\":[";
    bool firstDrop = true;
    for (int hp = 99; hp > 0; hp--) {
        const int drops = ppf_arcade_boss_drops(hp + 1, hp, 100);
        if (!drops) continue;
        std::cout << (firstDrop ? "[" : ",[") << hp << ','
            << ((drops & 2) ? PPF_ARCADE_LOOT_LIFE : PPF_ARCADE_LOOT_SHIELD) << ']';
        firstDrop = false;
    }
    std::cout << "],\"loot\":[";
    for (int tier = 0; tier < 2; ++tier) {
        std::cout << (tier ? ",[" : "[");
        for (int slot = 0; slot < 6 + tier; ++slot)
            std::cout << (slot ? "," : "") << ppf_arcade_flight_loot(tier * 12, slot + 6 + tier);
        std::cout << ']';
    }
    std::cout << "],\"spawns\":[";
    for (int stage = 0; stage <= 25; ++stage) {
        std::cout << (stage ? ",[" : "[");
        for (uint32_t i = 0; i < 384; ++i) {
            const auto s = ppf_arcade_spawn(true, stage * 600, i * 2654435761u, 0);
            const int role = ppf_arcade_enemy_role(s.prime, true, stage, i * 2246822519u + 73);
            std::cout << (i ? ",[" : "[") << s.number << ',' << s.prime << ',' << s.speed
                << ',' << s.delay_ms << ',' << s.lane << ',' << role << ']';
        }
        std::cout << ']';
    }
    std::cout << "]}\n";
}
