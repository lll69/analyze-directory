package lll69.analyze.v2;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;
import androidx.viewpager.widget.PagerAdapter;

import lll69.analyze.R;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;

public class PageAdapter extends PagerAdapter {
    static final int[] TITLES = {R.string.file_list, R.string.big_files, R.string.deep_files, R.string.search_files};

    final Context context;
    final View placeholder;
    final RecyclerView fileList, bigFiles, deepFiles, searchFiles;
    final SwipeRefreshLayout[] refreshViews = new SwipeRefreshLayout[TITLES.length];

    private RecyclerView newRecyclerViewWithScrollBars(LayoutInflater inflater) {
        return (RecyclerView) inflater.inflate(R.layout.recycler_view_with_scroll, null);
    }

    public PageAdapter(Context context) {
        this.context = context;
        placeholder = new View(context);
        LayoutInflater inflater = LayoutInflater.from(context);
        fileList = newRecyclerViewWithScrollBars(inflater);
        bigFiles = newRecyclerViewWithScrollBars(inflater);
        deepFiles = newRecyclerViewWithScrollBars(inflater);
        searchFiles = newRecyclerViewWithScrollBars(inflater);
        for (int i = 0; i < TITLES.length; i++) {
            SwipeRefreshLayout sw = new SwipeRefreshLayout(context);
            refreshViews[i] = sw;
            sw.setColorSchemeResources(R.color.design_default_color_secondary);
            View cv = getView(i);
            cv.setLayoutParams(new SwipeRefreshLayout.LayoutParams(MATCH_PARENT, MATCH_PARENT));
            sw.addView(cv);
        }
    }

    @Override
    public boolean isViewFromObject(@NonNull View view, @NonNull Object object) {
        return view == object;
    }

    @Override
    public int getCount() {
        return TITLES.length;
    }

    @Override
    public CharSequence getPageTitle(int position) {
        return context.getString(TITLES[position]);
    }

    private View getView(int pos) {
        switch (pos) {
            case 0:
                return fileList;
            case 1:
                return bigFiles;
            case 2:
                return deepFiles;
            case 3:
                return searchFiles;
        }
        return placeholder;
    }

    @Override
    public Object instantiateItem(@NonNull ViewGroup container, int position) {
        View view = refreshViews[position];
        container.addView(view);
        return view;
    }

    @Override
    public void destroyItem(@NonNull ViewGroup container, int position, @NonNull Object object) {
        container.removeView(refreshViews[position]);
    }
}
