package lll69.analyze.v2;

import javax.swing.*;
import java.time.Month;
import java.time.MonthDay;
import java.time.temporal.TemporalField;
import java.util.*;

public class TimeSegmentAnalyzer implements Runnable {
    public static final int SEGMENT_DAY = 0;
    public static final int SEGMENT_WEEK = 1;
    public static final int SEGMENT_HALF_MONTH = 2;
    public static final int SEGMENT_MONTH = 3;
    public static final int SEGMENT_3MONTH = 4;
    public static final int SEGMENT_6MONTH = 5;
    public static final int SEGMENT_YEAR = 6;
    final Callback callback;
    final Calendar calendar = Calendar.getInstance();
    int segment = SEGMENT_DAY;
    private FileItem showDir;
    private Collection<FileItem> itemList;

    public TimeSegmentAnalyzer(Callback callback) {
        this.callback = callback;
    }

    public void setSegment(int segment) {
        this.segment = segment;
    }

    public void setShowDir(FileItem showDir) {
        this.showDir = showDir;
    }

    public void setItemList(Collection<FileItem> itemList) {
        this.itemList = itemList;
    }

    private long mapTime(long time, boolean isEnd) {
        final Calendar cal = calendar;
        cal.setTimeInMillis(time);
        if (isEnd) {
            cal.set(Calendar.HOUR_OF_DAY, 23);
            cal.set(Calendar.MINUTE, 59);
            cal.set(Calendar.SECOND, 59);
            cal.set(Calendar.MILLISECOND, 999);
        } else {
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);
        }
        switch (segment) {
            case SEGMENT_DAY:
                break;
            case SEGMENT_WEEK:
                cal.set(Calendar.DAY_OF_WEEK, cal.getFirstDayOfWeek());
                if (isEnd) cal.add(Calendar.DAY_OF_WEEK, 6);
                break;
            case SEGMENT_HALF_MONTH:
                int dayOfMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH);
                int halfDays = (dayOfMonth + 1) / 2;
                if (isEnd) {
                    cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) >= halfDays ? dayOfMonth : halfDays - 1);
                } else {
                    cal.set(Calendar.DAY_OF_MONTH, cal.get(Calendar.DAY_OF_MONTH) >= halfDays ? halfDays : 1);
                }
                break;
            case SEGMENT_MONTH:
                cal.set(Calendar.DAY_OF_MONTH, isEnd ? cal.getActualMaximum(Calendar.DAY_OF_MONTH) : 1);
                break;
            case SEGMENT_3MONTH:
                cal.set(Calendar.MONTH, cal.get(Calendar.MONTH) / 3 * 3 + (isEnd ? 2 : 0));
                cal.set(Calendar.DAY_OF_MONTH, isEnd ? cal.getActualMaximum(Calendar.DAY_OF_MONTH) : 1);
                break;
            case SEGMENT_6MONTH:
                cal.set(Calendar.MONTH, cal.get(Calendar.MONTH) / 6 * 6 + (isEnd ? 5 : 0));
                cal.set(Calendar.DAY_OF_MONTH, isEnd ? cal.getActualMaximum(Calendar.DAY_OF_MONTH) : 1);
                break;
            case SEGMENT_YEAR:
                cal.set(Calendar.MONTH, isEnd ? Calendar.DECEMBER : Calendar.JANUARY);
                cal.set(Calendar.DAY_OF_MONTH, isEnd ? 31 : 1);
                break;
        }
        return cal.getTimeInMillis();
    }

    @Override
    public void run() {
        if (this.itemList == null) return;
        FileItem showDir = this.showDir;
        FileItem[] items = (FileItem[]) this.itemList.toArray(AnalyzeFrame.EMPTY_FILE_ITEM);
        int includeIndex = showDir == null ? -1 : ArrayUtil.indexOf(items, showDir);
        HashMap<Long, TimeSegmentStatItem> countMap = new HashMap<>();

        if (showDir == null || showDir.parent < 0 || includeIndex < 0) {
            for (FileItem item : items) {
                addItemToMap(countMap, item);
            }
        } else {
            int itemsLen = items.length;
            boolean[] excluded = new boolean[itemsLen];
            excluded[0] = true;
            excluded[includeIndex] = false;
            for (int i = 1; i < itemsLen; i++) {
                if (i != includeIndex && excluded[items[i].parent]) {
                    excluded[i] = true;
                }
            }
            excluded[includeIndex] = true;
            for (int i = 0; i < itemsLen; i++) {
                if (!excluded[i]) {
                    addItemToMap(countMap, items[i]);
                }
            }
        }
        this.callback.onTimeSegmentUpdated(countMap.values());
    }

    private void addItemToMap(Map<Long, TimeSegmentStatItem> countMap, FileItem item) {
        if ((item.flags & FileItem.TYPE_MASK) == FileItem.FILE && item.lastModified != 0) {
            long lastModified = item.lastModified;
            Long startTime = mapTime(lastModified, false);
            TimeSegmentStatItem count = countMap.get(startTime);
            if (count == null) {
                count = new TimeSegmentStatItem();
                count.startDate = startTime;
                count.endDate = mapTime(lastModified, true);
                countMap.put(startTime, count);
            }
            count.childCount++;
            count.size += item.size;
        }
    }

    /* JADX INFO: loaded from: analyze-directory-with-time-segment.jar:lll69/analyze/v2/TimeSegmentAnalyzer$Callback.class */
    public interface Callback {
        void onTimeSegmentUpdated(Collection<TimeSegmentStatItem> collection);
    }

    /* JADX INFO: loaded from: analyze-directory-with-time-segment.jar:lll69/analyze/v2/TimeSegmentAnalyzer$TimeSegmentStatItem.class */
    public static class TimeSegmentStatItem {
        long startDate;
        long endDate;
        long size;
        int childCount;
    }
}
