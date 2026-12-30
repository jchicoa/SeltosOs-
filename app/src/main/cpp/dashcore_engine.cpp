#include <jni.h>
#include <cmath>

extern "C" JNIEXPORT jstring JNICALL
Java_com_jchicoa_seltosos_native_NativeEngineBridge_engineVersion(JNIEnv* env, jobject) {
    return env->NewStringUTF("dashcore_engine-1.0");
}

extern "C" JNIEXPORT jfloat JNICALL
Java_com_jchicoa_seltosos_native_NativeEngineBridge_projectRouteMeters(
    JNIEnv*, jobject, jdouble lat1, jdouble lon1, jdouble lat2, jdouble lon2) {
    const double R = 6371000.0;
    const double dLat = (lat2 - lat1) * 3.141592653589793 / 180.0;
    const double dLon = (lon2 - lon1) * 3.141592653589793 / 180.0;
    const double a = std::sin(dLat / 2.0) * std::sin(dLat / 2.0) +
                     std::cos(lat1 * 3.141592653589793 / 180.0) *
                     std::cos(lat2 * 3.141592653589793 / 180.0) *
                     std::sin(dLon / 2.0) * std::sin(dLon / 2.0);
    return static_cast<jfloat>(2.0 * R * std::atan2(std::sqrt(a), std::sqrt(1.0 - a)));
}
