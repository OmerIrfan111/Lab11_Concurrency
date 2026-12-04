package lab11;

/** Task 1: two threads, one created from Thread and one from Runnable. */
public class NumberSquareThreads {

    /** Created by extending Thread: prints the numbers 1 to 10. */
    static class NumberThread extends Thread {
        NumberThread() {
            super("Numbers");
        }

        @Override
        public void run() {
            for (int i = 1; i <= 10; i++) {
                System.out.println(getName() + ": " + i);
                pause();
            }
        }
    }

    /** Created by implementing Runnable: prints the squares of 1 to 10. */
    static class SquareTask implements Runnable {
        @Override
        public void run() {
            for (int i = 1; i <= 10; i++) {
                System.out.println(Thread.currentThread().getName() + ": " + i * i);
                pause();
            }
        }
    }

    /** A short sleep so that the interleaving of the two threads is visible. */
    private static void pause() {
        try {
            Thread.sleep(10);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    public static void main(String[] args) throws InterruptedException {
        Thread numbers = new NumberThread();
        Thread squares = new Thread(new SquareTask(), "Squares");

        numbers.start();
        squares.start();

        // The main thread waits for both threads to finish.
        numbers.join();
        squares.join();
        System.out.println("Both threads finished.");
    }
}
