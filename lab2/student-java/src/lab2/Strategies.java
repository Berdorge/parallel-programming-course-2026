package lab2;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/* Стратегии выбора следующего потока.
 * FirstAlive — этап 1, Replay — этап 2, RandomPick — этап 3, Dfs — этап 4 (ограничение bound — этап 5).
 * enabled — номера потоков, которые могут сделать шаг, по возрастанию; last — прошлый выбранный (-1 в начале). */
public final class Strategies {
    private Strategies() {
    }

    /**
     * Всегда первый поток из enabled.
     */
    public static final class FirstAlive implements Strategy {
        public int pick(List<Integer> enabled, int last) {
            return enabled.getFirst();
        }
    }

    /**
     * Проигрывает трассу: на i-м решении выбирает поток trace[i] ('A' -> 0, 'B' -> 1).
     */
    public static final class Replay implements Strategy {
        private final String trace;
        private int index = 0;

        public Replay(String trace) {
            this.trace = trace;
        }

        /**
         * Сбросить позицию в трассе перед прогоном.
         */
        public void beginRun() {
            index = 0;
        }

        public int pick(List<Integer> enabled, int last) {
            if (index >= trace.length()) {
                throw new IllegalArgumentException("Trace too short");
            }
            int traced = trace.charAt(index) - 'A';
            if (!enabled.contains(traced)) {
                throw new IllegalArgumentException("Thread " + trace.charAt(index) + " is not enabled");
            }
            index++;
            return traced;
        }
    }

    /**
     * Случайный поток: enabled.get(rnd.nextInt(enabled.size())), rnd = new java.util.Random(seed).
     */
    public static final class RandomPick implements Strategy {
        private final Random random;

        public RandomPick(long seed) {
            this.random = new Random(seed);
        }

        public int pick(List<Integer> enabled, int last) {
            int index = this.random.nextInt(enabled.size());
            return enabled.get(index);
        }
    }

    /**
     * Stateless DFS по дереву выборов: каждый прогон с нуля, повторяет префикс прошлого и берёт следующий вариант.
     * bound — максимум вытеснений (этап 5); для dfs runner передаёт Integer.MAX_VALUE.
     */
    public static final class Dfs implements Strategy {
        private final List<Decision> path = new ArrayList<>();
        private final int bound;
        private int position;
        private int preemptions;

        private static final class Decision {
            final List<Integer> options;
            int selectedIndex;

            Decision(List<Integer> options) {
                this.options = options;
            }
        }

        public Dfs(int bound) {
            this.bound = bound;
        }

        /**
         * Подготовиться к новому прогону (позиция в пути, счётчик вытеснений).
         */
        public void beginRun() {
            position = 0;
            preemptions = 0;
        }

        public int pick(List<Integer> enabled, int last) {
            boolean canContinue = enabled.contains(last);
            if (position == path.size()) {
                List<Integer> options = canContinue && preemptions >= bound ? List.of(last) : enabled;
                path.add(new Decision(options));
            }
            Decision decision = path.get(position);
            position++;
            int next = decision.options.get(decision.selectedIndex);
            if (canContinue && next != last) {
                preemptions++;
            }
            return next;
        }

        /**
         * Выбрать следующий путь; false — дерево обойдено.
         */
        public boolean endRun() {
            while (!path.isEmpty()) {
                Decision decision = path.getLast();
                if (decision.selectedIndex + 1 < decision.options.size()) {
                    decision.selectedIndex++;
                    return true;
                }
                path.removeLast();
            }
            return false;
        }
    }
}
