
#ifndef FILE_ANALYZE_H
#define FILE_ANALYZE_H

#include <limits.h>

const int TYPE_FILE = 0, TYPE_DIR = 1, TYPE_LINK = 2, TYPE_DIR_LINK = 3;
const int TYPE_MASK = 3;

const int PERM_SHIFT = 2;
const int PERM_OWNER_READ = 1 << (8 + PERM_SHIFT);
const int PERM_OWNER_WRITE = 1 << (7 + PERM_SHIFT);
const int PERM_OWNER_EXEC = 1 << (6 + PERM_SHIFT);
const int PERM_GROUP_READ = 1 << (5 + PERM_SHIFT);
const int PERM_GROUP_WRITE = 1 << (4 + PERM_SHIFT);
const int PERM_GROUP_EXEC = 1 << (3 + PERM_SHIFT);
const int PERM_OTHERS_READ = 1 << (2 + PERM_SHIFT);
const int PERM_OTHERS_WRITE = 1 << (1 + PERM_SHIFT);
const int PERM_OTHERS_EXEC = 1 << PERM_SHIFT;

struct FileItem {
    int flags;

    char name[NAME_MAX + 1];

    long long size;
    short depth;
    int parent, childCount;
    long long lastModMillis;
};

int analyze(const char *path, std::vector<FileItem> &itemVec);

bool writeJson(const char *jsonPath, const char *rootPath, std::vector<FileItem> &itemVec);

#endif //FILE_ANALYZE_H
