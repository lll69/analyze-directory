package lll69.analyze.v1;

public class InterruptedError extends Error {
    public InterruptedError(InterruptedException cause) {
        super(cause);
    }
}
