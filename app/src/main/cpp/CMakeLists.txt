cmake_minimum_required(VERSION 3.22.1)
project("dashcore_engine")

add_library(dashcore_engine SHARED dashcore_engine.cpp)

find_library(log-lib log)
target_link_libraries(dashcore_engine ${log-lib})
