cmake_minimum_required(VERSION 3.18)
project(presencebridge CXX)
set(CMAKE_CXX_STANDARD 17)

# SDK_DIR is passed in by Gradle. It holds files extracted from Discord's AAR (never committed to git).
add_library(discord_partner_sdk SHARED IMPORTED)
set_target_properties(discord_partner_sdk PROPERTIES
    IMPORTED_LOCATION ${SDK_DIR}/jniLibs/${ANDROID_ABI}/libdiscord_partner_sdk.so)

add_library(presencebridge SHARED presence_jni.cpp)
target_include_directories(presencebridge PRIVATE ${SDK_DIR}/include)
target_link_libraries(presencebridge discord_partner_sdk log)
