package lll69.analyze.v2;

import java.awt.*;

public class PathLayout implements LayoutManager2 {
    private Component comp;

    @Override
    public void addLayoutComponent(String name, Component comp) {
        this.comp = comp;
    }

    @Override
    public void addLayoutComponent(Component comp, Object constraints) {
        this.comp = comp;
    }

    @Override
    public Dimension maximumLayoutSize(Container target) {
        return new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE);
    }

    @Override
    public float getLayoutAlignmentX(Container target) {
        return 0f;
    }

    @Override
    public float getLayoutAlignmentY(Container target) {
        return 0.5f;
    }

    @Override
    public void invalidateLayout(Container target) {
    }

    @Override
    public void removeLayoutComponent(Component comp) {
    }

    @Override
    public Dimension preferredLayoutSize(Container parent) {
        return comp.getPreferredSize();
    }

    @Override
    public Dimension minimumLayoutSize(Container parent) {
        return comp.getMinimumSize();
    }

    @Override
    public void layoutContainer(Container parent) {
        int width = parent.getWidth();
        int height = parent.getHeight();
        Dimension d = comp.getPreferredSize();
        int compWidth = d.width;
        int x = compWidth > width ? width - compWidth : 0;
        comp.setBounds(x, 0, compWidth, height);
    }
}
