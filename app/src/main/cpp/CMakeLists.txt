cmake_minimum_required(VERSION 3.4.1)
project(PrimeProFast)

set(CMAKE_CXX_FLAGS "${CMAKE_CXX_FLAGS} -O3 -ffast-math -funroll-loops -DNDEBUG")
set(CMAKE_C_FLAGS "${CMAKE_C_FLAGS} -O3 -ffast-math -funroll-loops -DNDEBUG")

set(GMP_INCLUDE_DIR "${CMAKE_CURRENT_SOURCE_DIR}/gmp/include")
set(GMP_LIBRARY_DIR "${CMAKE_CURRENT_SOURCE_DIR}/gmp/lib")
set(PPF_EXPERIMENTAL_GMP_DIR "" CACHE PATH "Staged ARM64 GMP headers and archives for a diagnostic-only build")

if(ANDROID_ABI STREQUAL "arm64-v8a")
    set(GMP_LIB_PATH "${GMP_LIBRARY_DIR}/arm64-v8a")
elseif(ANDROID_ABI STREQUAL "armeabi-v7a")
    set(GMP_LIB_PATH "${GMP_LIBRARY_DIR}/armeabi-v7a")
elseif(ANDROID_ABI STREQUAL "x86")
    set(GMP_LIB_PATH "${GMP_LIBRARY_DIR}/x86")
elseif(ANDROID_ABI STREQUAL "x86_64")
    set(GMP_LIB_PATH "${GMP_LIBRARY_DIR}/x86_64")
else()
    set(GMP_LIB_PATH "${GMP_LIBRARY_DIR}/arm64-v8a")
endif()

option(PPF_ANDROID_DIAGNOSTIC "Isolated Android diagnostic build" OFF)
if(PPF_EXPERIMENTAL_GMP_DIR)
    if(NOT PPF_ANDROID_DIAGNOSTIC OR NOT ANDROID_ABI STREQUAL "arm64-v8a")
        message(FATAL_ERROR "Experimental GMP requires an isolated ARM64 diagnostic build")
    endif()
    set(GMP_INCLUDE_DIR "${PPF_EXPERIMENTAL_GMP_DIR}/include")
    set(GMP_LIB_PATH "${PPF_EXPERIMENTAL_GMP_DIR}/lib")
    foreach(required "${GMP_INCLUDE_DIR}/gmp.h" "${GMP_INCLUDE_DIR}/gmpxx.h" "${GMP_LIB_PATH}/libgmp.a" "${GMP_LIB_PATH}/libgmpxx.a")
        if(NOT EXISTS "${required}")
            message(FATAL_ERROR "Missing experimental GMP file: ${required}")
        endif()
    endforeach()
endif()
include_directories(${GMP_INCLUDE_DIR})

add_library(ppf_engine STATIC
    ppf_engine.cpp
    ppf_standalone_engine.cpp
    ppf_c_api.cpp
    ppf_arcade.cpp
    ppf_prime_cards.cpp
    ppf_legendre_large.cpp
    ppf_mersenne.cpp
    ppf_factorization.cpp
    ppf_integer_expression.cpp
    ppf_match.cpp
)

target_link_libraries(ppf_engine ${GMP_LIB_PATH}/libgmp.a ${GMP_LIB_PATH}/libgmpxx.a)
target_compile_definitions(ppf_engine PRIVATE PPF_ANDROID_RANDOM_THREAD_SELECTION=1)

add_library(super_primos SHARED
    super_primos.cpp
)

add_library(super_primos_exe SHARED
    super_primos_standalone.cpp
)

find_library(log-lib log)

target_link_libraries(super_primos ppf_engine ${log-lib})
target_link_libraries(super_primos_exe ppf_engine ${log-lib})

if(PPF_ANDROID_DIAGNOSTIC)
    target_compile_definitions(ppf_engine PUBLIC PPF_ANDROID_DIAGNOSTIC=1)
    target_link_libraries(ppf_engine ${log-lib})
endif()
if(PPF_EXPERIMENTAL_GMP_DIR)
    # Keep the static GMP symbols private (same link mode as the validated diagnostic APK).
    set_property(TARGET super_primos super_primos_exe APPEND_STRING PROPERTY LINK_FLAGS " -Wl,--exclude-libs,libgmp.a:libgmpxx.a -Wl,--no-undefined")
endif()
