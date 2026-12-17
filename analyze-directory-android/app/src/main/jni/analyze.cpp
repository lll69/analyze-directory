#include <stdio.h>
#include <iostream>
#include <algorithm>
#include <cstring>
#include <vector>
#include <queue>

#include <dirent.h>
#include <sys/stat.h>
#include <unistd.h>

#include "rapidjson/writer.h"
#include "rapidjson/filewritestream.h"
#include "analyze.h"

std::vector<FileItem> itemVec;

void fillItem(char *path, FileItem &item) {
    struct stat st{};
    if (lstat(path, &st) == -1)return;
    if (S_ISDIR(st.st_mode))
        item.flags |= TYPE_DIR;
    if (S_ISLNK(st.st_mode))item.flags |= TYPE_LINK;
    if ((item.flags & TYPE_MASK) == TYPE_FILE)
        item.size = st.st_size;
    item.lastModMillis = st.st_mtim.tv_sec * 1000LL + st.st_mtim.tv_nsec / 1000000LL;
    item.flags |= ((st.st_mode & (S_IRWXU + S_IRWXG + S_IRWXO)) << PERM_SHIFT);
}

int analyze(const char *path, std::vector<FileItem> &itemVec) {
    int count = 0;

    struct Temp {
        char path[PATH_MAX + 1];
        FileItem item;
        int index;
    };
    std::queue<Temp> tempVec;
    Temp t{};
    t.item.parent = -1;
    strcpy(t.path, path);
    fillItem(t.path, t.item);
    itemVec.push_back(t.item);
    tempVec.push(t);

    char pathTemp[PATH_MAX + 1];
    pathTemp[0] = '\0';

    if (strcmp("/", path) == 0) do {
        Temp t0 = tempVec.front();
        tempVec.pop();
        DIR *dir = opendir(t0.path);
        if (dir == NULL)break;
        count++;
        int baseLength = strlen(t0.path);
        memcpy(pathTemp, t0.path, baseLength);
        pathTemp[baseLength++] = '/';
        pathTemp[baseLength] = '\0';

        dirent *child;
        while ((child = readdir(dir)) != NULL) {
            if (strcmp(".", child->d_name) == 0 || strcmp("..", child->d_name) == 0)continue;
            if (strcmp("dev", child->d_name) == 0 || strcmp("proc", child->d_name) == 0 ||
                strcmp("sys", child->d_name) == 0 || strcmp("media", child->d_name) == 0 ||
                strcmp("mnt", child->d_name) == 0)
                continue;
            Temp t{};
            t.index = itemVec.size();
            t.item.parent = t0.index;
            t.item.depth = t0.item.depth + 1;
            itemVec[t0.index].childCount++;
            memcpy(t.path, pathTemp, baseLength);
            strcpy(t.path + baseLength, child->d_name);
            strcpy(t.item.name, child->d_name);
            fillItem(t.path, t.item);
            itemVec.push_back(t.item);
            if ((t.item.flags & TYPE_MASK) == TYPE_DIR)
                tempVec.push(t);
            else if ((t.item.flags & TYPE_MASK) == TYPE_FILE) {
                FileItem item = t.item;
                while (item.parent != -1) {
                    itemVec[item.parent].size += t.item.size;
                    itemVec[item.parent].lastModMillis = std::max(
                            itemVec[item.parent].lastModMillis, t.item.lastModMillis);
                    item = itemVec[item.parent];
                }
            }
        }
        closedir(dir);
    } while (false);

    while (!tempVec.empty()) {
        Temp t0 = tempVec.front();
        tempVec.pop();
        DIR *dir = opendir(t0.path);
        if (dir == NULL)continue;
        count++;
        int baseLength = strlen(t0.path);
        memcpy(pathTemp, t0.path, baseLength);
        pathTemp[baseLength++] = '/';
        pathTemp[baseLength] = '\0';

        dirent *child;
        while ((child = readdir(dir)) != NULL) {
            if (strcmp(".", child->d_name) == 0 || strcmp("..", child->d_name) == 0)continue;
            Temp t{};
            t.index = itemVec.size();
            t.item.parent = t0.index;
            t.item.depth = t0.item.depth + 1;
            itemVec[t0.index].childCount++;
            memcpy(t.path, pathTemp, baseLength);
            strcpy(t.path + baseLength, child->d_name);
            strcpy(t.item.name, child->d_name);
            fillItem(t.path, t.item);
            itemVec.push_back(t.item);
            if ((t.item.flags & TYPE_MASK) == TYPE_DIR)
                tempVec.push(t);
            else if ((t.item.flags & TYPE_MASK) == TYPE_FILE) {
                FileItem item = t.item;
                while (item.parent != -1) {
                    itemVec[item.parent].size += t.item.size;
                    itemVec[item.parent].lastModMillis = std::max(
                            itemVec[item.parent].lastModMillis, t.item.lastModMillis);
                    item = itemVec[item.parent];
                }
            }
        }
        closedir(dir);
    }

    return count;
}

bool writeJson(FILE *outJson, const char *rootPath, std::vector<FileItem> &itemVec) {
    if (outJson != NULL) {
        char buffer[65536];
        rapidjson::FileWriteStream outStream(outJson, buffer, sizeof(buffer));
        writeJsonToStream(outStream, rootPath, itemVec);
        fclose(outJson);
        return true;
    } else {
        return false;
    }
}

bool writeJson(const char *jsonPath, const char *rootPath, std::vector<FileItem> &itemVec) {
    return writeJson(fopen(jsonPath, "w"), rootPath, itemVec);
}

int main(int argc, char *argv[]) {
    fprintf(stderr, "Folder analyzer v%s\n", VERSION);
    if (argc != 3) {
        fprintf(stderr, "Usage: %s <directory> <save JSON full path>\n", argv[0]);
        fprintf(stderr, "Usage: <save JSON full path> can be - to indicate stdout\n");
        return 1;
    }
    char jsonPath[PATH_MAX + 1]{0};
    char realPath[4096]{0};
    realpath(argv[1], realPath);
    if (strlen(realPath) == 0)strcpy(realPath, argv[1]);
    FILE *outJson;
    if (strcmp("-", argv[2]) == 0) {
        strcpy(jsonPath, "stdout");
        outJson = stdout;
    } else {
        realpath(argv[2], jsonPath);
        if (strlen(jsonPath) == 0)strcpy(jsonPath, argv[2]);
        outJson = fopen(jsonPath, "w");
    }
    if (outJson == NULL) {
        perror("Failed to open JSON file");
        return 1;
    }
    fprintf(stderr, "Start analyze %s\n", realPath);
    int count = analyze(realPath, itemVec);
    fprintf(stderr, "Analyze finished! Folder count: %d, Total count: %d\n", count,
            (int) itemVec.size());
    fprintf(stderr, "Writing to %s\n", jsonPath);
    if (writeJson(outJson, realPath, itemVec)) {
        fprintf(stderr, "Success\n");
        return 0;
    } else {
        perror("Failed to write JSON");
        return 1;
    }
}
