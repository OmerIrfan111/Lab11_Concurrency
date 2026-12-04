package lab11;

/** Task 2: three threads increment one shared counter 100 times each. */
public class SynchronizedCounter {

    static final int THREADS = 3;
    static final int INCREMENTS = 100;

    interface Counter {
        void increment();

        int get();
    }

    /** No synchronization: two threads can read the same old value. */
    static class UnsafeCounter implements Counter {
        private int count;

        @Override
        public void increment() {
            int current = count;      // read
            pause();                  // widens the gap so the race shows up
            count = current + 1;      // write
        }

        @Override
        public int get() {
            return count;
        }
    }

    /** synchronized lets only one thread at a time run the read-modify-write. */
    static class SafeCounter implements Counter {
        private int count;

        @Override
        public synchronized void increment() {
            int current = count;
            pause();
            count = current + 1;
        }

        @Override
        public synchronized int get() {
            return count;
        }
    }

    /** Sleeps for 1 ms between the read and the write. */
    private static void pause() {
        try {
            Thread.sleep(1);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    /** Runs the three threads on the given counter and returns the final value. */
    static int run(Counter counter) throws InterruptedException {
        Thread[] threads = new Thread[THREADS];
        for (int t = 0; t < THREADS; t++) {
            threads[t] = new Thread(() -> {
                for (int i = 0; i < INCREMENTS; i++) {
                    counter.increment();
                }
            }, "Worker-" + (t + 1));
            threads[t].start();
        }
        for (Thread thread : threads) {
            thread.join();
        }
        return counter.get();
    }

    public static void main(String[] args) throws InterruptedException {
        int expected = THREADS * INCREMENTS;
        System.out.println("Expected final value: " + expected);
        System.out.println();
        for (int trial = 1; trial <= 5; trial++) {
            int unsafe = run(new UnsafeCounter());
            int safe = run(new SafeCounter());
            System.out.printf(
                    "Run %d: without synchronization = %3d, with synchronized = %3d%n",
                    trial, unsafe, safe);
        }
    }
}
