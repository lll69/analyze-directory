package lll69.analyze.v2;

import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;

public class InputStreamWithProgress extends FilterInputStream implements StreamWithProgress{
    public long progress;

    protected InputStreamWithProgress(InputStream in) {
        super(in);
    }

    @Override
    public int read() throws IOException {
        int result = super.read();
        if (result != -1) progress++;
        return result;
    }

    @Override
    public int read(byte[] b, int off, int len) throws IOException {
        int result = super.read(b, off, len);
        if (result != -1) progress += result;
        return result;
    }

    @Override
    public long skip(long n) throws IOException {
        long result = super.skip(n);
        progress += result;
        return result;
    }

    @Override
    public long getProgress() {
        return progress;
    }
}
