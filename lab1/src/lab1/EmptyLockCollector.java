package lab1;

public class EmptyLockCollector implements MetricsCollector {
    @Override
    public void record(long value) {
        synchronized (this) {
        }
    }

    @Override
    public Snapshot snapshot() {
        long[] buckets = new long[256];
        return new Snapshot(
            buckets,
            0,
            0,
            Long.MAX_VALUE,
            0,
            0,
            0
        );
    }
}
