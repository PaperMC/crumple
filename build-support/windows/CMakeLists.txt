# Builds crumple-compress.dll and crumple-cipher.dll with MSVC. Run through build-support/compile-windows.ps1.
cmake_minimum_required(VERSION 3.21)
project(crumple-natives C)

get_filename_component(CRUMPLE_ROOT ${CMAKE_CURRENT_SOURCE_DIR}/../.. ABSOLUTE)

if(NOT MSVC)
    message(FATAL_ERROR "The Windows natives are built with MSVC (Visual Studio Build Tools)")
endif()
if(NOT DEFINED ENV{JAVA_HOME})
    message(FATAL_ERROR "JAVA_HOME must point to a JDK, which provides the JNI headers")
endif()

# Link the C runtime statically, so the DLLs don't depend on a Visual C++ redistributable. The policy default makes
# libdeflate's older cmake_minimum_required honour it too.
set(CMAKE_POLICY_DEFAULT_CMP0091 NEW)
set(CMAKE_MSVC_RUNTIME_LIBRARY "MultiThreaded")

set(LIBDEFLATE_BUILD_SHARED_LIB OFF CACHE BOOL "" FORCE)
set(LIBDEFLATE_BUILD_GZIP OFF CACHE BOOL "" FORCE)
add_subdirectory(${CRUMPLE_ROOT}/libdeflate ${CMAKE_BINARY_DIR}/libdeflate EXCLUDE_FROM_ALL)

file(TO_CMAKE_PATH "$ENV{JAVA_HOME}" JAVA_HOME)
set(C_DIR ${CRUMPLE_ROOT}/src/main/c)

foreach(target crumple-compress crumple-cipher)
    add_library(${target} SHARED ${C_DIR}/jni_util.c)
    target_include_directories(${target} PRIVATE ${JAVA_HOME}/include ${JAVA_HOME}/include/win32)
    target_compile_options(${target} PRIVATE /W3 /WX)
    set_target_properties(${target} PROPERTIES PREFIX "")
endforeach()

target_sources(crumple-compress PRIVATE ${C_DIR}/jni_zlib_deflate.c ${C_DIR}/jni_zlib_inflate.c)
target_link_libraries(crumple-compress PRIVATE libdeflate_static)

target_sources(crumple-cipher PRIVATE ${C_DIR}/jni_cipher_windows.c)
target_link_libraries(crumple-cipher PRIVATE bcrypt)
