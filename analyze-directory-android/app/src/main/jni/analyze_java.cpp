#include <vector>
#include <map>
#include <cerrno>
#include <jni.h>

#include "analyze.h"
#include "analyze_java_stream.h"

std::map<int, std::vector<FileItem>> map;

jfieldID hashId;
jclass itemClass, native2Class, oobClass, npeClass, outStreamClass;
jfieldID itemFlagsId, itemSizeId, itemDepthId, itemParentId, itemChildId, itemNameId, itemLastModId;
jmethodID itemNewId, itemCreateNativeStringId, outStreamWriteId;

void nullThrow(JNIEnv *env, const char *name) {
    char info[NAME_MAX];
    sprintf(info, "Object %s is null", name);
    env->ThrowNew(npeClass, info);
}

void oobThrow(JNIEnv *env, int pos, int size) {
    char info[NAME_MAX];
    sprintf(info, "Index: %d, Size: %d", pos, size);
    env->ThrowNew(oobClass, info);
}

void largeThrow(JNIEnv *env, const char *name, int size, int req) {
    char info[NAME_MAX];
    sprintf(info, "Array %s Size: %d, Required Size: %d", name, size, req);
    env->ThrowNew(oobClass, info);
}

bool jStreamWrite(JNIEnv *env, jobject jStream, jbyteArray buffer, jint len) {
    env->CallVoidMethod(jStream, outStreamWriteId, buffer, 0, len);
    return !env->ExceptionCheck();
}

extern "C" JNIEXPORT void JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_nativeInitClass(JNIEnv *env, jclass clazz) {
    native2Class = (jclass) (env->NewGlobalRef(clazz));
    hashId = env->GetFieldID(native2Class, "id", "I");
    oobClass = (jclass) (env->NewGlobalRef(env->FindClass("java/lang/IndexOutOfBoundsException")));
    npeClass = (jclass) (env->NewGlobalRef(env->FindClass("java/lang/NullPointerException")));
    outStreamClass = (jclass) (env->NewGlobalRef(env->FindClass("java/io/OutputStream")));
    itemClass = (jclass) (env->NewGlobalRef(env->FindClass("lll69/analyze/v2/FileItem")));
    itemNewId = env->GetMethodID(itemClass, "<init>", "()V");
    outStreamWriteId = env->GetMethodID(outStreamClass, "write", "([BII)V");
    itemCreateNativeStringId = env->GetMethodID(native2Class, "createNativeString",
                                                "(I)Ljava/lang/CharSequence;");
    itemFlagsId = env->GetFieldID(itemClass, "flags", "I");
    itemSizeId = env->GetFieldID(itemClass, "size", "J");
    itemDepthId = env->GetFieldID(itemClass, "depth", "S");
    itemParentId = env->GetFieldID(itemClass, "parent", "I");
    itemChildId = env->GetFieldID(itemClass, "childCount", "I");
    itemNameId = env->GetFieldID(itemClass, "name", "Ljava/lang/CharSequence;");
    itemLastModId = env->GetFieldID(itemClass, "lastModified", "J");
}

extern "C" JNIEXPORT void JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_nativeInit(JNIEnv *env, jobject thiz) {
    map[env->GetIntField(thiz, hashId)];
}

extern "C" JNIEXPORT jstring JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_getRealPath(JNIEnv *env, jclass clazz, jstring path) {
    if (path == NULL) {
        return NULL;
    }
    const char *pathStr = env->GetStringUTFChars(path, NULL);
    char result[PATH_MAX + 1]{0};
    realpath(pathStr, result);
    if (strlen(result) == 0) {
        env->ReleaseStringUTFChars(path, pathStr);
        return path;
    }
    env->ReleaseStringUTFChars(path, pathStr);
    return env->NewStringUTF(result);
}

extern "C" JNIEXPORT jint JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_analyze(JNIEnv *env, jobject thiz, jstring path) {
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];

    const char *pathCh = env->GetStringUTFChars(path, NULL);
    int result = analyze(pathCh, itemVec);
    env->ReleaseStringUTFChars(path, pathCh);
    return result;
}

extern "C" JNIEXPORT jint JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_getCount(JNIEnv *env, jobject thiz) {
    return map[env->GetIntField(thiz, hashId)].size();
}

void writeItem(JNIEnv *env, FileItem &item, jobject out) {
    env->SetIntField(out, itemFlagsId, item.flags);
    env->SetLongField(out, itemSizeId, item.size);
    env->SetShortField(out, itemDepthId, item.depth);
    env->SetIntField(out, itemParentId, item.parent);
    env->SetIntField(out, itemChildId, item.childCount);
    env->SetLongField(out, itemLastModId, item.lastModMillis);
}

extern "C" JNIEXPORT jstring JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_getItemAt(JNIEnv *env, jobject thiz, jobject out,
                                               jint position) {
    if (out == NULL) {
        nullThrow(env, "out");
        return NULL;
    }
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    if (position < 0 || position >= sizeVec) {
        oobThrow(env, position, sizeVec);
        return NULL;
    }
    FileItem &item = itemVec[position];
    writeItem(env, item, out);

    return env->NewStringUTF(item.name);
}

extern "C" JNIEXPORT jstring JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_getItemNameAt(JNIEnv *env, jobject thiz, jint position) {
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    if (position < 0 || position >= sizeVec) {
        oobThrow(env, position, sizeVec);
        return NULL;
    }
    FileItem &item = itemVec[position];
    return env->NewStringUTF(item.name);
}

extern "C" JNIEXPORT jboolean JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_copySizes(JNIEnv *env, jobject thiz, jlongArray out,
                                               jint startPos, jint len) {
    if (out == NULL) {
        nullThrow(env, "out");
        return JNI_FALSE;
    }
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    int lenTmp;
    if (startPos < 0 || startPos >= sizeVec) {
        oobThrow(env, startPos, sizeVec);
        return JNI_FALSE;
    } else if (len == 0) {
        return JNI_TRUE;
    } else if (len < 0 || (startPos + len) > sizeVec) {
        oobThrow(env, startPos + len, sizeVec);
        return JNI_FALSE;
    } else if ((lenTmp = env->GetArrayLength(out)) < len) {
        largeThrow(env, "out", lenTmp, len);
        return JNI_FALSE;
    }
    jlong *sizeArr = new jlong[len];
    for (int i = startPos, j = 0; j < len; i++, j++) {
        FileItem &item = itemVec[i];
        sizeArr[j] = item.size;
    }
    env->SetLongArrayRegion(out, 0, len, sizeArr);
    delete[] sizeArr;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_copyLastModifiedTimes(JNIEnv *env, jobject thiz,
                                                           jlongArray out,
                                                           jint startPos, jint len) {
    if (out == NULL) {
        nullThrow(env, "out");
        return JNI_FALSE;
    }
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    int lenTmp;
    if (startPos < 0 || startPos >= sizeVec) {
        oobThrow(env, startPos, sizeVec);
        return JNI_FALSE;
    } else if (len == 0) {
        return JNI_TRUE;
    } else if (len < 0 || (startPos + len) > sizeVec) {
        oobThrow(env, startPos + len, sizeVec);
        return JNI_FALSE;
    } else if ((lenTmp = env->GetArrayLength(out)) < len) {
        largeThrow(env, "out", lenTmp, len);
        return JNI_FALSE;
    }
    jlong *sizeArr = new jlong[len];
    for (int i = startPos, j = 0; j < len; i++, j++) {
        FileItem &item = itemVec[i];
        sizeArr[j] = item.lastModMillis;
    }
    env->SetLongArrayRegion(out, 0, len, sizeArr);
    delete[] sizeArr;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_copyChildCounts(JNIEnv *env, jobject thiz, jintArray out,
                                                     jint startPos, jint len) {
    if (out == NULL) {
        nullThrow(env, "out");
        return JNI_FALSE;
    }
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    int lenTmp;
    if (startPos < 0 || startPos >= sizeVec) {
        oobThrow(env, startPos, sizeVec);
        return JNI_FALSE;
    } else if (len == 0) {
        return JNI_TRUE;
    } else if (len < 0 || (startPos + len) > sizeVec) {
        oobThrow(env, startPos + len, sizeVec);
        return JNI_FALSE;
    } else if ((lenTmp = env->GetArrayLength(out)) < len) {
        largeThrow(env, "out", lenTmp, len);
        return JNI_FALSE;
    }
    jint *countArr = new jint[len];
    for (int i = startPos, j = 0; j < len; i++, j++) {
        FileItem &item = itemVec[i];
        countArr[j] = item.childCount;
    }
    env->SetIntArrayRegion(out, 0, len, countArr);
    delete[] countArr;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_copyItems(JNIEnv *env, jobject thiz, jobjectArray out,
                                               jint startPos, jint len) {
    if (out == NULL) {
        nullThrow(env, "out");
        return JNI_FALSE;
    }
    std::vector<FileItem> &itemVec = map[env->GetIntField(thiz, hashId)];
    int sizeVec = itemVec.size();
    int lenTmp;
    if (startPos < 0 || startPos >= sizeVec) {
        oobThrow(env, startPos, sizeVec);
        return JNI_FALSE;
    } else if (len == 0) {
        return JNI_TRUE;
    } else if (len < 0 || (startPos + len) > sizeVec) {
        oobThrow(env, startPos + len, sizeVec);
        return JNI_FALSE;
    } else if ((lenTmp = env->GetArrayLength(out)) < len) {
        largeThrow(env, "out", lenTmp, len);
        return JNI_FALSE;
    }
    for (int i = startPos, j = 0; j < len; i++, j++) {
        FileItem &item = itemVec[i];
        jobject jItem = env->NewObject(itemClass, itemNewId);
        writeItem(env, item, jItem);
        env->SetObjectArrayElement(out, j, jItem);
        jobject jName = env->CallObjectMethod(thiz, itemCreateNativeStringId, (jint) i);
        env->SetObjectField(jItem, itemNameId, jName);
        env->DeleteLocalRef(jName);
        env->DeleteLocalRef(jItem);
    }
    return JNI_TRUE;
}

extern "C" JNIEXPORT jint JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_saveJson__Ljava_lang_String_2Ljava_lang_String_2(
        JNIEnv *env, jobject thiz, jstring root_path, jstring write_path) {
    const char *rootPath = env->GetStringUTFChars(root_path, NULL);
    const char *writePath = env->GetStringUTFChars(write_path, NULL);
    bool result = writeJson(writePath, rootPath, map[env->GetIntField(thiz, hashId)]);
    int err = errno;
    env->ReleaseStringUTFChars(root_path, rootPath);
    env->ReleaseStringUTFChars(write_path, writePath);
    return result ? 0 : err;
}

extern "C" JNIEXPORT void JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_saveJson__Ljava_lang_String_2Ljava_io_OutputStream_2(
        JNIEnv *env, jobject thiz, jstring root_path, jobject j_stream) {
    const char *rootPath = env->GetStringUTFChars(root_path, NULL);
    try {
        char buffer[65536];
        JFileWriteStream stream(env, j_stream, buffer, sizeof(buffer));
        writeJsonToStream(stream, rootPath, map[env->GetIntField(thiz, hashId)]);
    } catch (bool) {
        // java exception
    }
    env->ReleaseStringUTFChars(root_path, rootPath);
}

extern "C" JNIEXPORT void JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_nativeFinalize(JNIEnv *env, jobject thiz) {
    int hash = env->GetIntField(thiz, hashId);
    map[hash].clear();
    map.erase(hash);
}
extern "C"
JNIEXPORT jstring JNICALL
Java_lll69_analyze_v2_AnalyzeNative2_strError(JNIEnv *env, jclass, jint err) {
    char *str = strerror(err);
    return str == NULL ? NULL : env->NewStringUTF(str);
}
