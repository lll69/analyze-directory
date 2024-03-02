LOCAL_PATH:= $(call my-dir)
MAIN_LOCAL_PATH:= $(call my-dir)
include $(CLEAR_VARS)
LOCAL_MODULE:= analyze_exec
LOCAL_SRC_FILES:= analyze.cpp
include $(BUILD_EXECUTABLE)