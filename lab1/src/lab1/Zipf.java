package lab1;

import java.util.Random;

public final class Zipf {
    private Zipf() {
    }

    public static long[] generate(int n, long seed) {
        double[] cdf = new double[1023];
        double total = 0;
        for (int k = 1; k <= 1023; k++) {
            total += 1.0 / Math.pow(k, 1.15);
            cdf[k - 1] = total;
        }
        for (int i = 0; i < cdf.length; i++) {
            cdf[i] /= total;
        }

        Random rnd = new Random(seed);
        long[] values = new long[n];
        for (int i = 0; i < n; i++) {
            double u = rnd.nextDouble();
            int lo = 0;
            int hi = cdf.length - 1;
            while (lo < hi) {
                int mid = (lo + hi) >>> 1;
                if (cdf[mid] < u) {
                    lo = mid + 1;
                } else {
                    hi = mid;
                }
            }
            values[i] = lo + 1;
        }
        return values;
    }
}
