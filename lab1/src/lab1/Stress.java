package lab1;

import java.util.Arrays;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Stress {
    private static final int ITERATIONS = 10_000;

    public static void main(String[] args) throws Exception {
        String mode = args[0];

        long[] values = Zipf.generate(1 << 20, 42);
        MetricsCollector collector = createCollector(mode);

        run(collector, values);
    }

    private static MetricsCollector createCollector(String mode) {
        return switch (mode) {
            case "baseline" -> new BaselineCollector();
            case "mutex" -> new MutexCollector();
            case "empty_lock" -> new EmptyLockCollector();
            case "striped" -> new StripedCollector();
            case "tlc" -> new ThreadLocalCollector();
            case "dbuf" -> new DoubleBufferCollector();
            default -> throw new IllegalArgumentException("Incorrect mode: " + mode);
        };
    }

    private static void run(MetricsCollector collector, long[] values)
        throws InterruptedException {
        AtomicBoolean stop = new AtomicBoolean(false);
        long[] ops = new long[4];
        Thread[] workers = new Thread[4];

        for (int k = 0; k < 4; k++) {
            final int idx = k;
            workers[k] = new Thread(() -> {
                long localCount = 0;
                int i = (idx * 1000) % values.length;
                while (!stop.get()) {
                    collector.record(values[i]);
                    localCount++;
                    if (++i == values.length) {
                        i = 0;
                    }
                }
                ops[idx] = localCount;
            });
            workers[k].start();
        }

        int broken = 0;
        int less = 0;
        int greater = 0;
        for (int i = 0; i < ITERATIONS; ++i) {
            Snapshot s = collector.snapshot();
            long sum = Arrays.stream(s.buckets()).sum();
            if (sum != s.count()) {
                broken++;
            }
            if (sum < s.count()) {
                less++;
            }
            if (sum > s.count()) {
                greater++;
            }
        }

        stop.set(true);
        for (Thread w : workers) {
            w.join();
        }

        long expected = Arrays.stream(ops).sum();
        long actual = collector.snapshot().count();

        System.out.println((double) broken / ITERATIONS * 100 + "%");
        System.out.println(less);
        System.out.println(greater);
        System.out.println(actual - expected);
    }
}
