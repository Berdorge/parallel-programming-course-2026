package lab2;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;
import java.util.concurrent.Semaphore;
import java.util.function.BooleanSupplier;

/* Этап 1: планировщик, который ведёт настоящие потоки строго по одному (передача хода через семафоры).
 * Этап 2: обнаружение deadlock в главном цикле и корректное завершение застрявших потоков.
 * Внутреннее устройство (свои классы, семафоры, вспомогательные методы для Shared и SchedLock) придумываете сами. */
public final class Scheduler {
    private static final ThreadLocal<ThreadState> myState = new ThreadLocal<>();

    /**
     * Если true, каждая операция с общими данными добавляет строку в log. Выставляет runner.
     */
    boolean logging;
    /**
     * Лог прогона: строки "<поток>  <операция>", например "A  lock mu", "A  balance -> 100".
     */
    final List<String> log = new ArrayList<>();
    /**
     * null, если deadlock не было; иначе "held={a:A, b:B}" (этап 2).
     */
    String deadlock;
    boolean aborted = false;

    final Semaphore schedulerSemaphore = new Semaphore(0);
    final List<ThreadState> states = new ArrayList<>();
    final List<SchedLock> locks = new ArrayList<>();
    StringBuilder trace = new StringBuilder();

    /**
     * Зарегистрировать поток. Потоки получают буквы A, B, C… в порядке вызова spawn.
     */
    public void spawn(Runnable body) {
        ThreadState state = new ThreadState(body);
        states.add(state);
    }

    /**
     * Запустить потоки и вести их по одному: на каждой паузе спросить strategy.pick(enabled, last).
     */
    public void run(Strategy strategy) {
        for (ThreadState state : states) {
            state.thread.start();
        }
        schedulerSemaphore.acquireUninterruptibly(states.size());
        try {
            runSteps(strategy);
        } finally {
            if (states.stream().anyMatch(state -> state.isAlive)) {
                abort();
            }
            joinWorkers();
        }
    }

    private void runSteps(Strategy strategy) {
        int last = -1;
        while (true) {
            List<Integer> enabled = new ArrayList<>();
            for (int i = 0; i < states.size(); i++) {
                ThreadState state = states.get(i);
                if (state.isAlive && (state.waitingCondition == null || state.waitingCondition.getAsBoolean())) {
                    enabled.add(i);
                }
            }
            if (enabled.isEmpty()) {
                if (states.stream().anyMatch(state -> state.isAlive)) {
                    deadlock = heldLocks();
                }
                break;
            }
            last = strategy.pick(enabled, last);
            ThreadState state = states.get(last);
            trace.append(state.thread.getName());
            state.semaphore.release();
            schedulerSemaphore.acquireUninterruptibly();
        }
    }

    private String heldLocks() {
        StringJoiner held = new StringJoiner(", ", "held={", "}");
        for (SchedLock lock : locks) {
            if (lock.owner != null) {
                held.add(lock.name + ":" + lock.owner.getName());
            }
        }
        return held.toString();
    }

    private void abort() {
        aborted = true;
        for (ThreadState state : states) {
            if (state.isAlive) {
                state.semaphore.release();
            }
        }
    }

    private void joinWorkers() {
        boolean interrupted = false;
        for (ThreadState state : states) {
            while (state.thread.isAlive()) {
                try {
                    state.thread.join();
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /**
     * Трасса прогона: буквы потоков, выбранных во всех решениях подряд, например "AAAABB".
     */
    public String traceString() {
        return trace.toString();
    }

    /**
     * window() из тестовых программ: пауза перед следующей операцией с общими данными обязательна.
     */
    public static void point() {
        log("window");
    }

    /**
     * Ждать, пока cond не станет true. До этого поток не попадает в enabled.
     */
    public static void await(BooleanSupplier cond) {
        pauseUntil(cond);
        log("await done");
    }

    static void pauseUntil(BooleanSupplier cond) {
        ThreadState state = myState.get();
        if (state != null) {
            state.waitingCondition = cond;
            state.pause();
            state.waitingCondition = null;
        }
    }

    public static void pause() {
        ThreadState state = myState.get();
        if (state != null) {
            state.pause();
        }
    }

    public static void log(String op) {
        ThreadState state = myState.get();
        if (state != null) {
            state.log(op);
        }
    }

    private static final class RunAbortedException extends RuntimeException {
    }

    final class ThreadState {
        final Semaphore semaphore;
        final Thread thread;
        boolean isAlive = true;
        BooleanSupplier waitingCondition = null;

        ThreadState(Runnable body) {
            String name = Character.toString('A' + states.size());
            this.semaphore = new Semaphore(0);
            this.thread = Thread.ofPlatform()
                .name(name)
                .unstarted(() -> {
                    myState.set(this);
                    try {
                        body.run();
                    } catch (RunAbortedException e) {
                    } finally {
                        isAlive = false;
                        schedulerSemaphore.release();
                    }
                });
        }

        void pause() {
            schedulerSemaphore.release();
            semaphore.acquireUninterruptibly();
            if (aborted) {
                throw new RunAbortedException();
            }
        }

        void log(String op) {
            if (logging) {
                log.add(thread.getName() + "  " + op);
            }
        }
    }
}
