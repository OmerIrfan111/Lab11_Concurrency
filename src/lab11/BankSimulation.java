package lab11;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/** Task 4: several client threads deposit to and withdraw from one account. */
public class BankSimulation {

    static final int INITIAL_BALANCE = 1000;
    static final int CLIENTS = 5;
    static final int TRANSACTIONS = 1000;

    interface Account {
        void deposit(int amount);

        /** Returns false, leaving the balance unchanged, if funds are insufficient. */
        boolean withdraw(int amount);

        int balance();
    }

    /** Thread-safe using synchronized methods. */
    static class SynchronizedAccount implements Account {
        private int balance = INITIAL_BALANCE;

        @Override
        public synchronized void deposit(int amount) {
            balance += amount;
        }

        @Override
        public synchronized boolean withdraw(int amount) {
            if (amount > balance) {
                return false;
            }
            balance -= amount;      // check and update happen under one lock
            return true;
        }

        @Override
        public synchronized int balance() {
            return balance;
        }
    }

    /** Thread-safe without locks, using AtomicInteger. */
    static class AtomicAccount implements Account {
        private final AtomicInteger balance = new AtomicInteger(INITIAL_BALANCE);

        @Override
        public void deposit(int amount) {
            balance.addAndGet(amount);
        }

        @Override
        public boolean withdraw(int amount) {
            while (true) {
                int current = balance.get();
                if (amount > current) {
                    return false;
                }
                // succeeds only if no other thread changed the balance meanwhile
                if (balance.compareAndSet(current, current - amount)) {
                    return true;
                }
            }
        }

        @Override
        public int balance() {
            return balance.get();
        }
    }

    /** One client: performs random transactions and records what succeeded. */
    static class Client extends Thread {
        private final Account account;
        int deposited;
        int withdrawn;
        int rejected;

        Client(String name, Account account) {
            super(name);
            this.account = account;
        }

        @Override
        public void run() {
            ThreadLocalRandom random = ThreadLocalRandom.current();
            for (int i = 0; i < TRANSACTIONS; i++) {
                int amount = random.nextInt(1, 501);
                if (random.nextBoolean()) {
                    account.deposit(amount);
                    deposited += amount;
                } else if (account.withdraw(amount)) {
                    withdrawn += amount;
                } else {
                    rejected++;
                }
            }
        }
    }

    /** Runs all clients and checks the final balance against their own records. */
    static boolean simulate(String title, Account account) throws InterruptedException {
        Client[] clients = new Client[CLIENTS];
        for (int c = 0; c < CLIENTS; c++) {
            clients[c] = new Client("Client-" + (c + 1), account);
            clients[c].start();
        }
        System.out.println("=== " + title + " ===");
        int expected = INITIAL_BALANCE;
        for (Client client : clients) {
            client.join();          // join makes the client's totals visible here
            expected += client.deposited - client.withdrawn;
            System.out.printf("%s  deposited %6d  withdrawn %6d  rejected %3d%n",
                    client.getName(), client.deposited, client.withdrawn, client.rejected);
        }
        boolean correct = expected == account.balance() && account.balance() >= 0;
        System.out.println("Expected balance: " + expected);
        System.out.println("Actual balance  : " + account.balance());
        System.out.println("Consistent      : " + correct);
        System.out.println();
        return correct;
    }

    public static void main(String[] args) throws InterruptedException {
        simulate("synchronized methods", new SynchronizedAccount());
        simulate("AtomicInteger", new AtomicAccount());
    }
}
