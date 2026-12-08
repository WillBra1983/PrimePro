#include "../app/src/main/cpp/ppf_c_api.h"

#include <array>
#include <cassert>

namespace {
uint64_t bit(int position) { return UINT64_C(1) << position; }
}

int main() {
    std::array<int32_t, PPF_MATCH_CELLS> colors{};
    std::array<uint64_t, PPF_MATCH_MAX_GROUPS> masks{};
    colors[0]=0;colors[1]=PPF_MATCH_BLACK;colors[2]=colors[3]=1;
    assert(ppf_match_groups(colors.data(),15,masks.data())==0); // no wildcards
    colors[0]=colors[1]=colors[2]=PPF_MATCH_BLACK;colors[3]=100;
    assert(ppf_match_groups(colors.data(),15,masks.data())==1);
    assert(masks[0]==(bit(0)|bit(1)|bit(2)));
    assert(ppf_match_groups(colors.data(),0,masks.data())==0);
    for(int i=0;i<PPF_MATCH_CELLS;i++)colors[i]=(i/PPF_MATCH_SIDE/3+i%PPF_MATCH_SIDE/3)%2;
    assert(ppf_match_groups(colors.data(),bit(PPF_MATCH_CELLS)-1,masks.data())==PPF_MATCH_MAX_GROUPS);

    std::array<int32_t,PPF_MATCH_CELLS> values{};
    const auto group=bit(0)|bit(1)|bit(2);
    colors.fill(0);
    auto event=ppf_match_resolve_generation(colors.data(),group,13);
    assert(event.points==13&&event.black_value==13&&event.output_color==99&&event.blast_mask==group);
    assert(event.blast_kind==0&&event.credited_mask==0);
    event=ppf_match_resolve_generation(colors.data(),group,15);
    assert(event.points==0&&event.black_value==0&&event.output_color==-1&&event.blast_mask==group);
    colors.fill(99);
    event=ppf_match_resolve_generation(colors.data(),group,9); // 3+3+3
    assert(event.points==0&&event.black_value==9&&event.output_color==99&&event.blast_mask==group);
    event=ppf_match_resolve_generation(colors.data(),group,17); // retained 9 + 3 + 5
    assert(event.points==17&&event.black_value==17&&event.output_color==100);
    event=ppf_match_resolve_generation(colors.data(),group|bit(3),28); // four odd primes
    assert(event.points==0&&event.black_value==28&&event.output_color==99);
    // A retained even composite can combine with three odd primes: 3+5+7+4=19.
    event=ppf_match_resolve_generation(colors.data(),group|bit(3),19);
    assert(event.points==19&&event.black_value==19&&event.output_color==100);
    assert(event.blast_mask==(group|bit(3)));
    event=ppf_match_resolve_generation(colors.data(),group|bit(3)|bit(4),19);
    assert(event.points==19&&event.black_value==19&&event.output_color==100);
    colors.fill(100);
    event=ppf_match_resolve_generation(colors.data(),group,53); // 13+17+23
    assert(event.points==53&&event.output_color==101);
    event=ppf_match_resolve_generation(colors.data(),group,49); // 13+17+19
    assert(event.points==0&&event.black_value==49&&event.output_color==100);
    colors.fill(101);event=ppf_match_resolve_generation(colors.data(),group,71);
    assert(event.output_color==102&&event.points==71&&event.blast_mask==group); // no other generations blasted
    colors[1]=100;event=ppf_match_resolve_generation(colors.data(),group,71);
    assert(event.blast_mask==0&&event.points==0&&event.black_value==0);
    colors.fill(999);event=ppf_match_resolve_generation(colors.data(),group,INT64_C(4294967291));
    assert(event.points==INT64_C(4294967291)&&event.black_value==INT64_C(4294967291)&&event.output_color==1000);
    assert(ppf_match_resolve_generation(colors.data(),bit(0)|bit(1),13).blast_mask==0);
    assert(ppf_match_resolve_generation(nullptr,group,13).blast_mask==0);
    assert(ppf_match_resolve_generation(colors.data(),group,-1).blast_mask==0);

    assert(ppf_match_phase_state(899,900,1)==PPF_MATCH_PLAYING);
    assert(ppf_match_phase_state(900,900,5)==PPF_MATCH_BONUS_PLAY);
    assert(ppf_match_phase_state(1700,900,1)==PPF_MATCH_BONUS_PLAY);
    assert(ppf_match_phase_state(1700,900,0)==PPF_MATCH_FINISHED_SUCCESS);
    assert(ppf_match_phase_state(899,900,0)==PPF_MATCH_FINISHED_PARTIAL);
    assert(ppf_match_phase_state(900,900,-1)==PPF_MATCH_FINISHED_SUCCESS);

    assert(ppf_match_level_target(1) == 1800 && ppf_match_level_target(24) == 8240);
    assert(ppf_match_level_moves(1) == 22 && ppf_match_level_moves(24) == 16);
    assert(ppf_match_stars(296, 900) == 0 && ppf_match_stars(297, 900) == 1);
    assert(ppf_match_stars(594, 900) == 2 && ppf_match_stars(899, 900) == 2);
    assert(ppf_match_stars(900, 900) == 3);
    assert(ppf_match_level_powers(1) == ppf_match_level_powers(5));
    assert((ppf_match_level_powers(2) & bit(PPF_MATCH_ROW_RAY)) != 0);
    assert((ppf_match_level_powers(1) & bit(PPF_MATCH_ROW_RAY)) == 0);
    assert(ppf_match_victory_rewards(1) == (bit(PPF_MATCH_HAMMER) | bit(PPF_MATCH_PLUS_1)));

    const int stride = PPF_MATCH_VALUE_TICKETS / 100;
    assert(ppf_match_draw_value(0) == 1 && ppf_match_draw_value(stride * 48 - 1) == 29);
    assert(ppf_match_draw_value(stride * 48) == 30 && ppf_match_draw_value(stride * 78) == 62);
    assert(ppf_match_draw_value(stride * 94) == 98 && ppf_match_draw_value(PPF_MATCH_VALUE_TICKETS - 1) == 149);
    values.fill(0);
    colors.fill(0);
    values[0] = 5;
    values[1] = 7;
    assert(ppf_match_local_pattern(values.data(), colors.data(), 2, 9, 2));
    assert(ppf_match_local_pattern(values.data(), colors.data(), 1, 5, 0));
    assert(!ppf_match_local_pattern(values.data(), colors.data(), 2, 10, 2));
    assert(ppf_match_polished_value(20, 1, 1) == 21);
    assert(ppf_match_polished_value(149, 1, 1) == 0);
    assert(ppf_match_polished_value(13, PPF_MATCH_BLACK, 1) == 0);
    assert(ppf_match_polished_value(53, 100, -1) == 0);
}
