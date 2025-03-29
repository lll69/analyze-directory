package lll69.analyze.v2;

import java.awt.*;
import java.awt.event.AWTEventListener;
import java.lang.ref.WeakReference;

public class WeakAwtEventListener implements AWTEventListener {
    private final WeakReference<AWTEventListener> listenerRef;

    public WeakAwtEventListener(AWTEventListener listener) {
        this.listenerRef = new WeakReference<>(listener);
    }

    @Override
    public void eventDispatched(AWTEvent event) {
        AWTEventListener listener = listenerRef.get();
        if (listener != null) {
            listener.eventDispatched(event);
        } else {
            Toolkit.getDefaultToolkit().removeAWTEventListener(this);
        }
    }
}
