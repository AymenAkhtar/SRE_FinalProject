package pos.repository;

import java.util.List;

import pos.domain.Transaction;

public interface TransactionRepository {
    List<Transaction> findAll();
    /** Saves a new transaction and returns it with its generated ID. */
    Transaction insert(Transaction transaction);
}
