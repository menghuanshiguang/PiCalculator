cmake_minimum_required(VERSION 3.18.1)
project("picore")

add_library(picore SHARED native-pi.c)

target_link_libraries(picore
    android
    log
    m)
