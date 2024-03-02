#include <iostream>
#include <cstring>
#include <vector>
#include <queue>

#include <dirent.h>
#include <sys/stat.h>
#include <unistd.h>

#include "rapidjson/writer.h"
#include "rapidjson/filewritestream.h"
#include "analyze.h"

#define VERSION "2.0"
#define SEPARATOR "/"

std::vector<FileItem> itemVec;

void fillItem(char *path, FileItem &item) {
    struct stat st{};
    if (lstat(path, &st) == -1)return;
    if (S_ISDIR(st.st_mode))
        item.flags |= TYPE_DIR;
    if (S_ISLNK(st.st_mode))item.flags |= TYPE_LINK;
    if ((item.flags & TYPE_MASK) == TYPE_FILE)
        item.size = st.st_size;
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

    while (!tempVec.empty()) {
        Temp t0 = tempVec.front();
        tempVec.pop();
        DIR *dir = opendir(t0.path);
        if (dir == NULL)continue;
        count++;
        chdir(t0.path);

        dirent *child;
        while ((child = readdir(dir)) != NULL) {
            if (strcmp(".", child->d_name) == 0 || strcmp("..", child->d_name) == 0)continue;
            Temp t{};
            t.index = itemVec.size();
            t.item.parent = t0.index;
            t.item.depth = t0.item.depth + 1;
            itemVec[t0.index].childCount++;
            realpath(child->d_name, t.path);
            strcpy(t.item.name, child->d_name);
            fillItem(t.path, t.item);
            itemVec.push_back(t.item);
            if ((t.item.flags & TYPE_MASK) == TYPE_DIR)
                tempVec.push(t);
            else if ((t.item.flags & TYPE_MASK) == TYPE_FILE) {
                FileItem item = t.item;
                while (item.parent != -1) {
                    itemVec[item.parent].size += t.item.size;
                    item = itemVec[item.parent];
                }
            }
        }
        closedir(dir);
    }

    return count;
}

bool writeJson(const char *jsonPath, const char *rootPath, std::vector<FileItem> &itemVec) {
    FILE *outJson = fopen(jsonPath, "w");
    if (outJson != NULL) {
        char buffer[65536];
        rapidjson::FileWriteStream outStream(outJson, buffer, sizeof(buffer));
        rapidjson::Writer<rapidjson::FileWriteStream> writer(outStream);
        writer.StartObject();
        writer.Key("version");
        writer.String(VERSION);
        writer.Key("gen");
        writer.String(VERSION);
        writer.Key("separator");
        writer.String(SEPARATOR);
        writer.Key("path");
        writer.String(rootPath);
        writer.Key("data");
        writer.StartArray();
        for (FileItem &item:itemVec) {
            writer.StartObject();
            writer.Key("f");
            writer.Int(item.flags);
            writer.Key("n");
            writer.String(item.name);
            writer.Key("s");
            writer.Int64(item.size);
            writer.Key("d");
            writer.Int(item.depth);
            writer.Key("p");
            writer.Int(item.parent);
            writer.Key("c");
            writer.Int(item.childCount);
            writer.EndObject();
        }
        writer.EndArray();
        writer.EndObject();
        writer.Flush();
        outStream.Flush();
        fclose(outJson);
        return true;
    } else {
        return false;
    }
}

int main(int argc, char *argv[]) {
    printf("Folder analyzer v%s\n", VERSION);
    if (argc != 3) {
        printf("Usage: %s <directory> <save JSON full path>\n", argv[0]);
        return 0;
    }
    char jsonPath[PATH_MAX + 1]{0};
    realpath(argv[2], jsonPath);
    if (strlen(jsonPath) == 0)strcpy(jsonPath, argv[2]);
    char realPath[4096]{0};
    realpath(argv[1], realPath);
    if (strlen(realPath) == 0)strcpy(realPath, argv[1]);
    printf("Start analyze %s\n", realPath);
    int count = analyze(realPath, itemVec);
    printf("Analyze finished! Folder count: %d, Total count: %d\n", count, itemVec.size());
    printf("Writing to %s\n", jsonPath);
    if (writeJson(jsonPath, realPath, itemVec)) {
        printf("Success\n");
    } else {
        perror("Failed to write JSON");
    }
}
