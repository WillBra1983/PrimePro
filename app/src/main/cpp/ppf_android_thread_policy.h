#ifndef PPF_ANDROID_THREAD_POLICY_H
#define PPF_ANDROID_THREAD_POLICY_H

#include <algorithm>

namespace ppf {

// Four independent search workers on capable Android devices. Do not
// oversubscribe a phone with fewer CPUs available to its app process.
// A caller may explicitly request fewer workers, never more than the budget.
inline int android_threads_for_capacity(unsigned available, int requested = 0) {
    const int budget = static_cast<int>(std::min(available ? available : 1u, 4u));
    return requested > 0 ? std::min(requested, budget) : budget;
}

} // namespace ppf
#endif
