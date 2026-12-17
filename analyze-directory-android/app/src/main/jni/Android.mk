# building libanalyze_exec.so as executable needs ev-check-module-filename
ev-check-module-filename :=

LOCAL_PATH:= $(call my-dir)
MAIN_LOCAL_PATH:= $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE:= analyze_exec
LOCAL_SRC_FILES:= analyze.cpp
LOCAL_MODULE_FILENAME := libanalyze_exec.so
include $(BUILD_EXECUTABLE)
include $(CLEAR_VARS)
LOCAL_MODULE:= analyze
LOCAL_SRC_FILES:= analyze.cpp analyze_java.cpp
LOCAL_CFLAGS += -fexceptions
include $(BUILD_SHARED_LIBRARY)
