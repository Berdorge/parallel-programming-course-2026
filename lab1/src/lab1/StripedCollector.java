package lab1;

import java.util.concurrent.atomic.AtomicLong;

public class StripedCollector implements MetricsCollector {
    private final long[] buckets = new long[256];
    private final Object[] locks = new Object[16];
    private final AtomicLong count = new AtomicLong(0);
    private final AtomicLong sum = new AtomicLong(0);
    private final AtomicLong min = new AtomicLong(Long.MAX_VALUE);
    private final AtomicLong max = new AtomicLong(0);

    public StripedCollector() {
        for (int i = 0; i < locks.length; ++i) {
            locks[i] = new Object();
        }
    }

    @Override
    public void record(long value) {
        int b = (int) Math.min(value / 4, 255);

        Object lock = locks[b % 16];
        synchronized (lock) {
            buckets[b]++;
        }

        count.incrementAndGet();
        sum.addAndGet(value);

        long currentMin = min.get();
        while (value < currentMin && !min.weakCompareAndSetPlain(currentMin, value)) {
            currentMin = min.get();
        }

        long currentMax = max.get();
        while (value > currentMax && !max.weakCompareAndSetPlain(currentMax, value)) {
            currentMax = max.get();
        }
    }

    @Override
    public Snapshot snapshot() {
        long[] copy = new long[buckets.length];

        for (int l = 0; l < locks.length; ++l) {
            synchronized (locks[l]) {
                for (int i = l; i < copy.length; i += 16) {
                    copy[i] = buckets[i];
                }
            }
        }

        long cnt = count.get();
        return new Snapshot(
            copy,
            cnt,
            sum.get(),
            min.get(),
            max.get(),
            MetricsCollector.percentile(copy, cnt, 0.50),
            MetricsCollector.percentile(copy, cnt, 0.99)
        );
    }
}
