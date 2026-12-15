package lab1;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class DoubleBufferCollector implements MetricsCollector {
    private final List<ThreadBuffers> allBuffers = new ArrayList<>();
    private final Object allBuffersLock = new Object();
    private volatile int active = 0;

    private final ThreadLocal<ThreadBuffers> myBuffers = ThreadLocal.withInitial(() -> {
        ThreadBuffers b = new ThreadBuffers();
        synchronized (allBuffersLock) {
            allBuffers.add(b);
        }
        return b;
    });

    private final long[] globalBuckets = new long[256];
    private long globalCount = 0;
    private long globalSum = 0;
    private long globalMin = Long.MAX_VALUE;
    private long globalMax = 0;

    @Override
    public void record(long value) {
        ThreadBuffers my = myBuffers.get();
        int b;
        while (true) {
            b = active;
            my.inside.set(b);
            if (active == b) {
                break;
            }
            my.inside.setRelease(-1);
        }
        int bucket = (int) Math.min(value / 4, 255);
        my.buckets[b][bucket]++;
        my.count[b]++;
        my.sum[b] += value;
        if (value < my.min[b]) {
            my.min[b] = value;
        }
        if (value > my.max[b]) {
            my.max[b] = value;
        }
        my.inside.setRelease(-1);
    }

    @Override
    public Snapshot snapshot() {
        synchronized (allBuffersLock) {
            int old = active;
            active = 1 - old;
            for (ThreadBuffers b : allBuffers) {
                while (b.inside.get() == old) {
                    Thread.onSpinWait();
                }
                for (int i = 0; i < globalBuckets.length; ++i) {
                    globalBuckets[i] += b.buckets[old][i];
                    b.buckets[old][i] = 0;
                }
                globalCount += b.count[old];
                globalSum += b.sum[old];
                globalMin = Math.min(globalMin, b.min[old]);
                globalMax = Math.max(globalMax, b.max[old]);
                b.count[old] = 0;
                b.sum[old] = 0;
                b.min[old] = Long.MAX_VALUE;
                b.max[old] = 0;
            }
            return new Snapshot(
                Arrays.copyOf(globalBuckets, globalBuckets.length),
                globalCount,
                globalSum,
                globalMin,
                globalMax,
                MetricsCollector.percentile(globalBuckets, globalCount, 0.50),
                MetricsCollector.percentile(globalBuckets, globalCount, 0.99)
            );
        }
    }

    static final class ThreadBuffers {
        final long[][] buckets = new long[2][256];
        final long[] count = {0, 0};
        final long[] sum = {0, 0};
        final long[] min = {Long.MAX_VALUE, Long.MAX_VALUE};
        final long[] max = {0, 0};
        final AtomicInteger inside = new AtomicInteger(-1);
    }
}
