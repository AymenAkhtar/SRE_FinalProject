package pos.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import pos.domain.Product;
import pos.domain.Transaction;
import pos.domain.TransactionItem;
import pos.repository.ProductRepository;
import pos.repository.TransactionRepository;

/**
 * Transaction report. Legacy ReportPanel filtered rows with Swing RowFilters
 * (business rule inside the view); the date filter is now a service method.
 */
public class ReportService {
    public record TransactionRow(int transactionId, String productId, String productName,
                                 String productDescription, String customerId, int quantity, LocalDate date) {}

    private final TransactionRepository transactions;
    private final ProductRepository products;

    public ReportService(TransactionRepository transactions, ProductRepository products) {
        this.transactions = transactions;
        this.products = products;
    }

    /** One row per item; both dates are inclusive and may be null (= open-ended). */
    public List<TransactionRow> transactionReport(LocalDate from, LocalDate to) {
        if (from != null && to != null && to.isBefore(from))
            throw new ValidationException("End Date is before Start Date, please correct");

        Map<String, Product> productById = products.findAll().stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<TransactionRow> rows = new ArrayList<>();
        for (Transaction t : transactions.findAll()) {
            if (from != null && t.date().isBefore(from)) continue;
            if (to != null && t.date().isAfter(to)) continue;
            for (TransactionItem item : t.items()) {
                Product p = productById.get(item.productId());
                rows.add(new TransactionRow(t.id(), item.productId(), p == null ? "?" : p.getName(),
                        p == null ? "?" : p.getDescription(), t.customerId(), item.quantity(), t.date()));
            }
        }
        return rows;
    }
}
