package lab11;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/** Task 3: concurrent readers and writers with no explicit synchronization. */
public class ConcurrentCollections {

    static final int WRITERS = 4;
    static final int READERS = 3;
    static final int ITEMS_PER_WRITER = 250;

    private static final List<String> list = new CopyOnWriteArrayList<>();
    private static final Map<String, Integer> map = new ConcurrentHashMap<>();

    /** Adds unique items to the list and updates a shared tally in the map. */
    static void write(int id) {
        for (int i = 0; i < ITEMS_PER_WRITER; i++) {
            list.add("W" + id + "-" + i);
            // merge is atomic, so no update to the same key is lost
            map.merge("key" + (i % 5), 1, Integer::sum);
        }
    }

    /** Iterates over both structures while the writers are still changing them. */
    static int read() {
        int passes = 0;
        do {
            for (String item : list) {          // iterates over a snapshot
                if (item == null) {
                    throw new IllegalStateException("corrupted list");
                }
            }
            for (int value : map.values()) {    // weakly consistent iterator
                if (value <= 0) {
                    throw new IllegalStateException("corrupted map");
                }
            }
            passes++;
        } while (list.size() < WRITERS * ITEMS_PER_WRITER);
        return passes;
    }

    public static void main(String[] args) throws InterruptedException, ExecutionException {
        ExecutorService pool = Executors.newFixedThreadPool(WRITERS + READERS);
        List<Future<Integer>> readers = new ArrayList<>();
        List<Future<?>> writers = new ArrayList<>();
        try {
            for (int r = 0; r < READERS; r++) {
                readers.add(pool.submit(ConcurrentCollections::read));
            }
            for (int w = 1; w <= WRITERS; w++) {
                int id = w;
                writers.add(pool.submit(() -> write(id)));
            }
            // get() rethrows any exception raised inside a thread
            for (Future<?> writer : writers) {
                writer.get();
            }
            for (int r = 0; r < READERS; r++) {
                System.out.println("Reader " + (r + 1) + " completed "
                        + readers.get(r).get() + " pass(es) without errors");
            }
        } finally {
            pool.shutdown();
        }

        int expected = WRITERS * ITEMS_PER_WRITER;
        int tally = map.values().stream().mapToInt(Integer::intValue).sum();
        System.out.println();
        System.out.println("CopyOnWriteArrayList size : " + list.size()
                + " (expected " + expected + ")");
        System.out.println("Unique items in list      : " + list.stream().distinct().count());
        System.out.println("ConcurrentHashMap total   : " + tally
                + " (expected " + expected + ")");
        for (int k = 0; k < 5; k++) {
            System.out.println("  key" + k + " = " + map.get("key" + k));
        }
    }
}
