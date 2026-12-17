// Tencent is pleased to support the open source community by making RapidJSON available.
// 
// Copyright (C) 2015 THL A29 Limited, a Tencent company, and Milo Yip.
//
// Licensed under the MIT License (the "License"); you may not use this file except
// in compliance with the License. You may obtain a copy of the License at
//
// http://opensource.org/licenses/MIT
//
// Unless required by applicable law or agreed to in writing, software distributed 
// under the License is distributed on an "AS IS" BASIS, WITHOUT WARRANTIES OR 
// CONDITIONS OF ANY KIND, either express or implied. See the License for the 
// specific language governing permissions and limitations under the License.

/*
 * Copyright 2026 lll69
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

#ifndef FILE_ANALYZE_JAVA_STREAM_H_
#define FILE_ANALYZE_JAVA_STREAM_H_

#include "rapidjson/stream.h"
#include <cstdio>
#include <jni.h>

bool jStreamWrite(JNIEnv *env, jobject jStream, jbyteArray buffer, jint len);

//! Wrapper of Java file stream for output using JNI.
/*!
    \note implements Stream concept
*/
class JFileWriteStream {
public:
    typedef char Ch;    //!< Character type. Only support char.

    JFileWriteStream(JNIEnv *env, jobject jStream, char* buffer, size_t bufferSize) : buffer_(buffer), bufferEnd_(buffer + bufferSize), current_(buffer_) {
        RAPIDJSON_ASSERT(env != 0);
        RAPIDJSON_ASSERT(jStream != 0);
        env_ = env;
        jStream_ = env->NewGlobalRef(jStream);
        jBufferArray_ = env->NewByteArray(bufferSize);
    }

    ~JFileWriteStream() {
        env_->DeleteGlobalRef(jStream_);
    }

    void Put(char c) {
        if (current_ >= bufferEnd_)
            Flush();

        *current_++ = c;
    }

    void PutN(char c, size_t n) {
        size_t avail = static_cast<size_t>(bufferEnd_ - current_);
        while (n > avail) {
            std::memset(current_, c, avail);
            current_ += avail;
            Flush();
            n -= avail;
            avail = static_cast<size_t>(bufferEnd_ - current_);
        }

        if (n > 0) {
            std::memset(current_, c, n);
            current_ += n;
        }
    }

    void Flush() {
        if (current_ != buffer_) {
            jint len = static_cast<jint>(current_ - buffer_);
            env_->SetByteArrayRegion(jBufferArray_, 0, len,
                                     reinterpret_cast<const jbyte *>(buffer_));
            bool result = jStreamWrite(env_, jStream_, jBufferArray_, len);
            if (!result) {
                throw result;
            }
            current_ = buffer_;
        }
    }

    // Not implemented
    char Peek() const { RAPIDJSON_ASSERT(false); return 0; }
    char Take() { RAPIDJSON_ASSERT(false); return 0; }
    size_t Tell() const { RAPIDJSON_ASSERT(false); return 0; }
    char* PutBegin() { RAPIDJSON_ASSERT(false); return 0; }
    size_t PutEnd(char*) { RAPIDJSON_ASSERT(false); return 0; }

private:
    // Prohibit copy constructor & assignment operator.
    JFileWriteStream(const JFileWriteStream&);
    JFileWriteStream& operator=(const JFileWriteStream&);

    JNIEnv *env_;
    jobject jStream_;
    jbyteArray jBufferArray_;
    char *buffer_;
    char *bufferEnd_;
    char *current_;
};

#endif // FILE_ANALYZE_JAVA_STREAM_H_
