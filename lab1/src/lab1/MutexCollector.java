package lab1;

public class MutexCollector implements MetricsCollector {
    private final long[] buckets = new long[256];
    private long count = 0;
    private long sum = 0;
    private long min = Long.MAX_VALUE;
    private long max = 0;

    @Override
    public void record(long value) {
        synchronized (this) {
            int b = (int) Math.min(value / 4, 255);
            buckets[b]++;
            count++;
            sum += value;
            min = Math.min(min, value);
            max = Math.max(max, value);
        }
    }

    @Override
    public Snapshot snapshot() {
        synchronized (this) {
            long[] copy = buckets.clone();
            return new Snapshot(
                copy,
                count,
                sum,
                min,
                max,
                MetricsCollector.percentile(copy, count, 0.50),
                MetricsCollector.percentile(copy, count, 0.99)
            );
        }
    }
}
