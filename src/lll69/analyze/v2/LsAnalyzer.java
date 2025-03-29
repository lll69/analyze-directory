package lll69.analyze.v2;

import javax.swing.*;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;

public class LsAnalyzer extends Thread {
    AnalyzeThread data;
    InputStream in;
    String charset;
    Throwable lastException;
    public volatile boolean finished;
    Runnable finishRunnable;

    public LsAnalyzer() {
        super("LsAnalyzer");
    }

    @Override
    public void run() {
        ArrayList<FileItem> items = new ArrayList<>();
        data.items = items;
        data.separator = '/';
        data.finished = true;
        boolean listing = false;
        int currentDirIndex = -1;
        FileItem currentDirItem = null;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, charset))) {
            String line;
            read:
            while ((line = reader.readLine()) != null) {
                int lineLength = line.length();
                if (lineLength == 0) {
                    listing = false;
                    continue;
                }
                if (!listing && line.charAt(lineLength - 1) == ':') {
                    //int spaceIndex = line.indexOf(' ');
                    //if ((spaceIndex == -1) || (lineLength >= 3 && line.charAt(0) == '\'' && line.charAt(lineLength - 2) == '\'')) {
                    String currentDir;
                    // a path
                    if (lineLength > 2 && line.indexOf(lineLength - 2) == '/') {
                        currentDir = line.substring(0, lineLength - 2);
                    } else {
                        currentDir = line.substring(0, lineLength - 1);
                    }
                    listing = true;
                    if (currentDirIndex == -1) {
                        data.file = currentDir;
                        String[] split = currentDir.split("/");
                        currentDirIndex = 0;
                        currentDirItem = new FileItem();
                        currentDirItem.flags = FileItem.DIR;
                        currentDirItem.name = split.length == 0 ? currentDir : split[split.length - 1];
                        currentDirItem.parent = -1;
                        items.add(currentDirItem);
                    } else {
                        int itemLen = items.size();
                        FileItem item = items.get(0);
                        String itemName = StringCache.get(item.name);
                        if (!itemName.endsWith("/")) itemName += '/';
                        if (currentDir.startsWith(itemName)) {
                            currentDir = currentDir.substring(itemName.length());
                        } else {
                            throw new RuntimeException("Invalid path: " + currentDir + " for parent " + Utils2.getPath(data, item, false));
                        }
                        String remainingPath = currentDir;
                        int remainingLength = remainingPath.length();
                        int index = 0;
                        split:
                        while (true) {
                            int slashIndex = remainingPath.indexOf('/');
                            String firstPathSegment = slashIndex == -1 ? remainingPath : remainingPath.substring(0, slashIndex);
                            for (int i = index + 1; i < itemLen; i++) {
                                FileItem childItem = items.get(i);
                                itemName = StringCache.get(childItem.name);
                                if (firstPathSegment.equals(itemName)) {
                                    if (slashIndex == -1 || slashIndex == remainingLength - 1) {
                                        currentDirIndex = i;
                                        currentDirItem = childItem;
                                        currentDir = itemName;
                                        break split;
                                    } else {
                                        item = childItem;
                                        remainingPath = remainingPath.substring(slashIndex + 1);
                                        remainingLength -= (slashIndex + 1);
                                        continue split;
                                    }
                                }
                            }
                            new RuntimeException("Invalid path: " + currentDir + " for parent " + Utils2.getPath(data, item, false)).printStackTrace();
                            continue read;
                        }
                    }
                    continue;
                    //}
                }
                String fileName;
                long size = 0;
                int flags = 0;
                if (lineLength > 2 && line.charAt(0) == '\'' && line.charAt(lineLength - 1) == '\'') {
                    // a file name
                    fileName = line.substring(1, lineLength - 1);
                } else {
                    int spaceIndex = line.indexOf(' ');
                    if (spaceIndex == -1) {
                        // a file name
                        fileName = line;
                    } else {
                        // standard line
                        if (spaceIndex != 10) {
                            // multiple files in one line
                            processMultipleFiles(items, currentDirIndex, line);
                            continue;
                        }
                        switch (line.charAt(0)) {
                            case 'd':
                                flags |= FileItem.DIR;
                                break;
                            case 'l':
                                flags |= FileItem.LINK;
                                break;
                        }
                        if (line.charAt(1) != '-') flags |= FileItem.OWNER_READ;
                        if (line.charAt(2) != '-') flags |= FileItem.OWNER_WRITE;
                        if (line.charAt(3) != '-') flags |= FileItem.OWNER_EXECUTE;
                        if (line.charAt(4) != '-') flags |= FileItem.GROUP_READ;
                        if (line.charAt(5) != '-') flags |= FileItem.GROUP_WRITE;
                        if (line.charAt(6) != '-') flags |= FileItem.GROUP_EXECUTE;
                        if (line.charAt(7) != '-') flags |= FileItem.OTHERS_READ;
                        if (line.charAt(8) != '-') flags |= FileItem.OTHERS_WRITE;
                        if (line.charAt(9) != '-') flags |= FileItem.OTHERS_EXECUTE;

                        char lastChar = '\0';
                        for (int i = 0; i < 3; i++) {
                            while (spaceIndex < lineLength && (lastChar = line.charAt(spaceIndex)) == ' ') {
                                spaceIndex++;
                            }
                            if (lastChar == '\'') {
                                spaceIndex = line.indexOf('\'', spaceIndex);
                            } else {
                                spaceIndex = line.indexOf(' ', spaceIndex);
                            }
                            if (spaceIndex == -1 || spaceIndex >= lineLength) {
                                invalidLine(line);
                                break;
                            }
                        }
                        if (spaceIndex == -1 || spaceIndex >= lineLength) {
                            invalidLine(line);
                            continue;
                        }
                        while (spaceIndex < lineLength && line.charAt(spaceIndex) == ' ') {
                            spaceIndex++;
                        }
                        int lastSpaceIndex = spaceIndex;
                        spaceIndex = line.indexOf(' ', spaceIndex);
                        if (spaceIndex == -1) {
                            invalidLine(line);
                            continue;
                        }
                        try {
                            size = Long.parseLong(line.substring(lastSpaceIndex, spaceIndex));
                        } catch (NumberFormatException ignored) {
                        }

                        // find file name
                        spaceIndex = lineLength - 1;
                        if (line.charAt(spaceIndex) == '\'') {
                            spaceIndex = line.lastIndexOf('\'', spaceIndex - 1) - 1;
                        } else {
                            spaceIndex = line.lastIndexOf(' ');
                        }
                        if (spaceIndex < 0) {
                            // invalid line
                            continue;
                        }
                        if (spaceIndex >= 4 && line.charAt(spaceIndex - 2) == '-' && line.charAt(spaceIndex - 1) == '>') {
                            // a link
                            spaceIndex -= 3;
                            lastSpaceIndex = spaceIndex - 1;
                            if (line.charAt(lastSpaceIndex) == '\'') {
                                lastSpaceIndex = line.lastIndexOf('\'', lastSpaceIndex - 1) - 1;
                            } else {
                                lastSpaceIndex = line.lastIndexOf(' ', lastSpaceIndex);
                            }
                        } else {
                            lastSpaceIndex = spaceIndex;
                            spaceIndex = lineLength;
                        }
                        if (lastSpaceIndex < 0 || lastSpaceIndex + 1 >= spaceIndex) {
                            // invalid line
                            continue;
                        }
                        fileName = line.substring(lastSpaceIndex + 1, spaceIndex);
                    }
                }

                int nameLength = fileName.length();
                if (nameLength > 1 && fileName.charAt(nameLength - 1) == '/') {
                    fileName = fileName.substring(0, nameLength - 1);
                }
                if (nameLength <= 2 && (".".equals(fileName) || "..".equals(fileName))) {
                    continue;
                }

                FileItem item = new FileItem();
                item.flags = flags;
                item.name = fileName;
                item.size = size;
                item.depth = (short) (currentDirItem.depth + 1);
                item.parent = currentDirIndex;
                items.add(item);
                currentDirItem.childCount++;
                item = currentDirItem;
                while (item.parent != -1) {
                    item.size += size;
                    item = items.get(item.parent);
                }
            }
        } catch (Exception | OutOfMemoryError e) {
            lastException = e;
            e.printStackTrace();
        }
        finished = true;
        SwingUtilities.invokeLater(finishRunnable);
    }

    void invalidLine(String line) {
        throw new RuntimeException("Invalid line: " + line);
    }

    void processMultipleFiles(ArrayList<FileItem> items, int dirIndex, String line) {

    }
}
