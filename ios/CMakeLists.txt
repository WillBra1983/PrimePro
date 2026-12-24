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
    "${CPP_ROOT}/ppf_integer_expression.cpp"
    "${CPP_ROOT}/ppf_match.cpp"
)

target_include_directories(ppf_core PUBLIC "${CPP_ROOT}" "${GMP_INCLUDE}")
target_compile_options(ppf_core PRIVATE -O3 -ffast-math -funroll-loops -DNDEBUG)

# TestFlight experiment: only the 4097-8192-bit automatic iOS worker budget.
# Keep the candidate generation, GMP parameters and other platforms unchanged.
set(PPF_IOS_8192_THREADS "4" CACHE STRING "iOS automatic worker setting for 4097-8192-bit searches (3, 4 or experimental 8)")
set_property(CACHE PPF_IOS_8192_THREADS PROPERTY STRINGS 3 4 8)
if(NOT PPF_IOS_8192_THREADS MATCHES "^(3|4|8)$")
    message(FATAL_ERROR "PPF_IOS_8192_THREADS must be 3, 4 or 8")
endif()
target_compile_definitions(ppf_core PRIVATE PPF_IOS_8192_THREADS=${PPF_IOS_8192_THREADS})
message(STATUS "iOS 4097-8192-bit automatic worker cap: ${PPF_IOS_8192_THREADS}")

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
