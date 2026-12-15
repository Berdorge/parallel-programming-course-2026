package lab1;

public interface MetricsCollector {
    void record(long value);

    Snapshot snapshot();

    static long percentile(long[] buckets, long count, double fraction) {
        if (count == 0) {
            return 0;
        }
        double threshold = count * fraction;
        long accumulated = 0;
        for (int i = 0; i < buckets.length; i++) {
            accumulated += buckets[i];
            if (accumulated >= threshold) {
                return i * 4L;
            }
        }
        return (buckets.length - 1) * 4L;
    }
}
