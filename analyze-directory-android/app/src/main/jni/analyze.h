
#ifndef FILE_ANALYZE_H
#define FILE_ANALYZE_H

#include <limits.h>
#include "rapidjson/stream.h"
#include "rapidjson/writer.h"

#define JSON_VERSION "2.0"
#define VERSION "2.1.2"
#define GENERATOR VERSION "-c"
#define PROGRAM "lll69.analyze.v2"
#define SEPARATOR "/"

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

template<typename OutputStream>
void writeJsonDesc(rapidjson::Writer<OutputStream> &writer) {
    writer.Key("desc");
    writer.StartObject();
    writer.Key("n");
    writer.String("name");
    writer.Key("s");
    writer.String("size");
    writer.Key("d");
    writer.String("depth");
    writer.Key("p");
    writer.String("parent");
    writer.Key("c");
    writer.String("childCount");
    writer.Key("m");
    writer.String("lastModified");
    writer.Key("f");
    {
        writer.StartObject();
        writer.Key("DIR");
        writer.Int(TYPE_DIR);
        writer.Key("LINK");
        writer.Int(TYPE_LINK);
        writer.Key("IRUSR");
        writer.Int(PERM_OWNER_READ);
        writer.Key("IWUSR");
        writer.Int(PERM_OWNER_WRITE);
        writer.Key("IXUSR");
        writer.Int(PERM_OWNER_EXEC);
        writer.Key("IRGRP");
        writer.Int(PERM_GROUP_READ);
        writer.Key("IWGRP");
        writer.Int(PERM_GROUP_WRITE);
        writer.Key("IXGRP");
        writer.Int(PERM_GROUP_EXEC);
        writer.Key("IROTH");
        writer.Int(PERM_OTHERS_READ);
        writer.Key("IWOTH");
        writer.Int(PERM_OTHERS_WRITE);
        writer.Key("IXOTH");
        writer.Int(PERM_OTHERS_EXEC);
        writer.EndObject();
    }
    writer.EndObject();
}

template<typename OutputStream>
void writeJsonToStream(
        OutputStream &outStream, const char *rootPath, std::vector<FileItem> &itemVec) {
    rapidjson::Writer<OutputStream> writer(outStream);
    writer.StartObject();
    writer.Key("version");
    writer.String(JSON_VERSION);
    writer.Key("program");
    writer.String(PROGRAM);
    writer.Key("gen");
    writer.String(GENERATOR);
    writer.Key("separator");
    writer.String(SEPARATOR);
    writer.Key("path");
    writer.String(rootPath);
    writeJsonDesc(writer);
    writer.Key("data");
    writer.StartArray();
    for (FileItem &item: itemVec) {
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
        writer.Key("m");
        writer.Int64(item.lastModMillis);
        writer.EndObject();
    }
    writer.EndArray();
    writer.EndObject();
    writer.Flush();
    outStream.Flush();
}

#endif //FILE_ANALYZE_H
