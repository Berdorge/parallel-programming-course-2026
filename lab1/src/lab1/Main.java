package lab1;

import java.util.Arrays;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

public final class Main {
    private static final int WARMUP_SECONDS = 5;
    private static final int RUN_SECONDS = 5;
    private static final int RUNS = 5;

    public static void main(String[] args) throws Exception {
        String mode = args[0];
        int threads = Integer.parseInt(args[1]);

        long[] values = Zipf.generate(1 << 20, 42);
        MetricsCollector collector = createCollector(mode);

        double rate = measurePoint(collector, values, threads);

        System.out.println(collector.snapshot().count());
        System.out.printf("%.0f%n", rate);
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

    private static double measurePoint(MetricsCollector collector, long[] values, int threads)
        throws InterruptedException {
        run(collector, values, threads, WARMUP_SECONDS);
        System.err.println("warmup done");

        double[] results = new double[RUNS];
        for (int i = 0; i < RUNS; i++) {
            results[i] = run(collector, values, threads, RUN_SECONDS);
            System.err.printf("run %d: %.2f M ops/s%n", i + 1, results[i] / 1e6);
        }
        Arrays.sort(results);
        return results[RUNS / 2];
    }

    private static double run(MetricsCollector collector, long[] values, int threads, int seconds)
        throws InterruptedException {
        CountDownLatch start = new CountDownLatch(1);
        AtomicBoolean stop = new AtomicBoolean(false);
        long[] ops = new long[threads];
        Thread[] workers = new Thread[threads];

        for (int k = 0; k < threads; k++) {
            final int idx = k;
            workers[k] = new Thread(() -> {
                long localCount = 0;
                int i = (idx * 1000) % values.length;
                try {
                    start.await();
                } catch (InterruptedException e) {
                    return;
                }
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

        long t0 = System.nanoTime();
        start.countDown();
        Thread.sleep(seconds * 1000L);
        stop.set(true);
        long t1 = System.nanoTime();
        for (Thread w : workers) {
            w.join();
        }

        long total = 0;
        for (long o : ops) {
            total += o;
        }
        return total / ((t1 - t0) / 1e9);
    }
}
