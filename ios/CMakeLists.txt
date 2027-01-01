cmake_minimum_required(VERSION 3.22)
project(PrimeProFastIOS LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(CPP_ROOT "${CMAKE_CURRENT_LIST_DIR}/../app/src/main/cpp")
set(GMP_INCLUDE "${CPP_ROOT}/gmp/include")
set(GMP_LIB "${CPP_ROOT}/gmp/lib/ios-arm64")

add_library(ppf_core STATIC
    "${CPP_ROOT}/ppf_engine.cpp"
    "${CPP_ROOT}/ppf_standalone_engine.cpp"
    "${CPP_ROOT}/ppf_c_api.cpp"
    "${CPP_ROOT}/ppf_arcade.cpp"
    "${CPP_ROOT}/ppf_prime_cards.cpp"
    "${CPP_ROOT}/ppf_legendre_large.cpp"
    "${CPP_ROOT}/ppf_mersenne.cpp"
    "${CPP_ROOT}/ppf_factorization.cpp"
    "${CPP_ROOT}/ppf_primality_proof.cpp"
    "${CPP_ROOT}/ppf_interval_stream.cpp"
    "${CPP_ROOT}/ppf_integer_expression.cpp"
    "${CPP_ROOT}/ppf_match.cpp"
)

target_include_directories(ppf_core PUBLIC "${CPP_ROOT}" "${GMP_INCLUDE}")
target_compile_options(ppf_core PRIVATE -O3 -ffast-math -funroll-loops -DNDEBUG)

# iOS random-prime card: the user selects 1-8 workers at runtime.
target_compile_definitions(ppf_core PRIVATE PPF_IOS_RANDOM_THREAD_SELECTION=1)
set(PPF_IOS_PRIME_SEARCH_MODE "0" CACHE STRING "0=original; 1=wheel; 2=wheel+grouped; 3=wheel+grouped+batch; 4=window 262k; 5=window 1M")
if(NOT PPF_IOS_PRIME_SEARCH_MODE MATCHES "^[0-5]$")
    message(FATAL_ERROR "Invalid PPF_IOS_PRIME_SEARCH_MODE")
endif()
if(PPF_IOS_PRIME_SEARCH_MODE STREQUAL "4")
    target_compile_definitions(ppf_core PRIVATE PPF_RANDOM_WINDOW_SEARCH=1 PPF_RANDOM_WINDOW_BOUND=262144)
elseif(PPF_IOS_PRIME_SEARCH_MODE STREQUAL "5")
    target_compile_definitions(ppf_core PRIVATE PPF_RANDOM_WINDOW_SEARCH=1 PPF_RANDOM_WINDOW_BOUND=1048576)
elseif(NOT PPF_IOS_PRIME_SEARCH_MODE STREQUAL "0")
    target_compile_definitions(ppf_core PRIVATE PPF_IOS_PRIME_SEARCH_MODE=${PPF_IOS_PRIME_SEARCH_MODE})
endif()

if(EXISTS "${GMP_LIB}/lib/libgmp.a" AND EXISTS "${GMP_LIB}/lib/libgmpxx.a")
    set(GMP_A "${GMP_LIB}/lib/libgmp.a")
    set(GMPXX_A "${GMP_LIB}/lib/libgmpxx.a")
elseif(EXISTS "${GMP_LIB}/libgmp.a" AND EXISTS "${GMP_LIB}/libgmpxx.a")
    set(GMP_A "${GMP_LIB}/libgmp.a")
    set(GMPXX_A "${GMP_LIB}/libgmpxx.a")
else()
    message(FATAL_ERROR "GMP iOS incompleto (libgmp.a + libgmpxx.a). Rode scripts/build-gmp-ios.sh")
endif()

target_link_libraries(ppf_core PUBLIC "${GMP_A}" "${GMPXX_A}")
