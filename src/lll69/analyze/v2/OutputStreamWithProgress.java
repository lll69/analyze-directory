package lll69.analyze.v2;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.OutputStream;

public class OutputStreamWithProgress extends FilterOutputStream implements StreamWithProgress {
    private long progress;

    public OutputStreamWithProgress(OutputStream out) {
        super(out);
    }

    @Override
    public void write(int b) throws IOException {
        super.write(b);
        progress++;
    }

    @Override
    public void write(byte[] b, int off, int len) throws IOException {
        super.write(b, off, len);
        progress += len;
    }

    @Override
    public long getProgress() {
        return progress;
    }
}
