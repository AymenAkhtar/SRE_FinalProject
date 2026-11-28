package pos.repository;

import java.util.function.Supplier;

/** Runs work as one atomic unit (all-or-nothing). */
public interface TransactionRunner {
    <T> T inTransaction(Supplier<T> work);
}
