package ru.nsu.solovev.models;

import java.util.List;
import java.util.Map;
import java.util.HashMap;

public class BranchInventory {
    private int branch_number;
    private String branch_address;
    private List<Batch> batches;

    public int getBranchNumber() { return branch_number; }
    public void setBranchNumber(int branch_number) { this.branch_number = branch_number; }

    public String getBranchAddress() { return branch_address; }
    public void setBranchAddress(String branch_address) { this.branch_address = branch_address; }

    public List<Batch> getBatches() { return batches; }
    public void setBatches(List<Batch> batches) { this.batches = batches; }

    // Получение общего количества конкретной книги во всех партиях
    public int getTotalCopiesByIsbn(String isbn) {
        int total = 0;
        if (batches != null) {
            for (Batch batch : batches) {
                if (batch.getBooks() != null) {
                    for (Book book : batch.getBooks()) {
                        if (book.getIsbn().equals(isbn)) {
                            total += book.getCopiesCount();
                        }
                    }
                }
            }
        }
        return total;
    }

    public boolean checkAvailability(List<OrderBook> orderBooks, Map<String, Integer> missingQuantities) {
        boolean allAvailable = true;
        for (OrderBook orderBook : orderBooks) {
            int available = getTotalCopiesByIsbn(orderBook.getIsbn());
            int requested = orderBook.getCopiesCount();
            if (available < requested) {
                allAvailable = false;
                missingQuantities.put(orderBook.getIsbn(), requested - available);
            }
        }
        return allAvailable;
    }

    public static class Batch {
        private int batch_number;
        private String date_receipt;
        private List<Book> books;

        public int getBatchNumber() { return batch_number; }
        public void setBatchNumber(int batch_number) { this.batch_number = batch_number; }

        public String getDateReceipt() { return date_receipt; }
        public void setDateReceipt(String date_receipt) { this.date_receipt = date_receipt; }

        public List<Book> getBooks() { return books; }
        public void setBooks(List<Book> books) { this.books = books; }
    }
}