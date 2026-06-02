package ru.nsu.solovev.ui;

import ru.nsu.solovev.api.ApiClient;
import ru.nsu.solovev.api.ApiResponse;
import ru.nsu.solovev.api.CreateOrderResponse;
import ru.nsu.solovev.models.*;
import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import java.awt.*;
import java.io.IOException;
import java.util.*;
import java.util.List;

public class BookListFrame extends JFrame {
    private final ApiClient apiClient;
    private final String phone;
    private final ClientHomeFrame parentFrame;

    private BookTableModel tableModel;
    private JTable bookTable;
    private JTextField searchField = new JTextField(20);
    private JButton viewCartButton;


    private Map<String, Integer> cartMap = new HashMap<>();

    private List<String> selectedAuthors = new ArrayList<>();
    private List<String> selectedGenres = new ArrayList<>();
    private List<String> selectedSubgenres = new ArrayList<>();

    public BookListFrame(ApiClient apiClient, String phone, ClientHomeFrame parentFrame) {
        this.apiClient = apiClient;
        this.phone = phone;
        this.parentFrame = parentFrame;

        setTitle("Каталог книг");
        setSize(1200, 650);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);

        initComponents();
        loadBooks();
    }

    private void initComponents() {
        setLayout(new BorderLayout());

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        topPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        topPanel.add(new JLabel("Поиск:"));
        topPanel.add(searchField);

        JButton btnSearch = new JButton("Найти");
        btnSearch.addActionListener(e -> loadBooks());
        topPanel.add(btnSearch);

        topPanel.add(Box.createHorizontalStrut(20));

        JButton btnAuthors = new JButton("Авторы");
        btnAuthors.addActionListener(e -> openFilter("authors", "Выбор авторов", selectedAuthors));
        topPanel.add(btnAuthors);

        JButton btnGenres = new JButton("Жанры");
        btnGenres.addActionListener(e -> openFilter("genres", "Выбор жанров", selectedGenres));
        topPanel.add(btnGenres);

        JButton btnSubgenres = new JButton("Поджанры");
        btnSubgenres.addActionListener(e -> openFilter("subgenres", "Выбор поджанров", selectedSubgenres));
        topPanel.add(btnSubgenres);

        JButton btnClearFilters = new JButton("Сбросить");
        btnClearFilters.addActionListener(e -> clearFilters());
        topPanel.add(btnClearFilters);

        JButton btnBack = new JButton("На главную");
        btnBack.addActionListener(e -> backToHome());
        topPanel.add(btnBack);

        add(topPanel, BorderLayout.NORTH);

        tableModel = new BookTableModel();
        bookTable = new JTable(tableModel);
        bookTable.setRowHeight(28);
        bookTable.setFont(new Font("Dialog", Font.PLAIN, 12));
        bookTable.getTableHeader().setFont(new Font("Dialog", Font.BOLD, 12));

        bookTable.getColumnModel().getColumn(0).setPreferredWidth(40);   // ✓ (чекбокс)
        bookTable.getColumnModel().getColumn(1).setPreferredWidth(250);  // название
        bookTable.getColumnModel().getColumn(2).setPreferredWidth(180);  // авторы
        bookTable.getColumnModel().getColumn(3).setPreferredWidth(100);  // жанры
        bookTable.getColumnModel().getColumn(4).setPreferredWidth(100);  // издатель
        bookTable.getColumnModel().getColumn(5).setPreferredWidth(60);   // год
        bookTable.getColumnModel().getColumn(6).setPreferredWidth(80);   // цена
        bookTable.getColumnModel().getColumn(7).setPreferredWidth(50);   // возраст
        bookTable.getColumnModel().getColumn(8).setPreferredWidth(80);   // кол-во

        bookTable.getColumnModel().getColumn(8).setCellEditor(new QuantityEditor());

        bookTable.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mouseClicked(java.awt.event.MouseEvent evt) {
                if (evt.getClickCount() == 2) {
                    int row = bookTable.getSelectedRow();
                    if (row >= 0) {
                        showBookDetails(tableModel.getBookAt(row));
                    }
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(bookTable);
        add(scrollPane, BorderLayout.CENTER);

        JPanel bottomPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bottomPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        viewCartButton = new JButton("Корзина (" + getCartTotalCount() + ")");
        viewCartButton.addActionListener(e -> showCart());
        bottomPanel.add(viewCartButton);

        JButton checkoutButton = new JButton("Оформить заказ");
        checkoutButton.addActionListener(e -> checkout());
        bottomPanel.add(checkoutButton);

        JButton myOrdersButton = new JButton("Мои заказы");
        myOrdersButton.addActionListener(e -> showMyOrders());
        bottomPanel.add(myOrdersButton);

        add(bottomPanel, BorderLayout.SOUTH);
    }

    private int getCartTotalCount() {
        return cartMap.values().stream().mapToInt(Integer::intValue).sum();
    }

    private void updateCartButton() {
        viewCartButton.setText("🛒 Корзина (" + getCartTotalCount() + ")");
    }

    private void clearFilters() {
        searchField.setText("");
        selectedAuthors.clear();
        selectedGenres.clear();
        selectedSubgenres.clear();
        loadBooks();
    }

    private void backToHome() {
        dispose();
        if (parentFrame != null) {
            parentFrame.setVisible(true);
        }
    }

    private void loadBooks() {
        try {
            String searchText = searchField.getText().trim();
            if (searchText.isEmpty()) searchText = null;

            List<Book> books = apiClient.getBooks(phone, searchText, selectedAuthors, selectedGenres, selectedSubgenres);
            tableModel.setBooks(books);

            if (books.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Книги не найдены.");
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @SuppressWarnings("unchecked")
    private void openFilter(String filterKey, String title, List<String> targetList) {
        try {
            ApiResponse response = apiClient.getAllFilters();
            if (!response.isSuccess() || response.getData() == null) return;

            Map<String, List<String>> allFilters = (Map<String, List<String>>) response.getData();
            List<String> items = allFilters.get(filterKey);
            if (items == null || items.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Нет доступных " + title.toLowerCase());
                return;
            }

            JDialog dialog = new JDialog(this, title, true);
            dialog.setLayout(new BorderLayout());

            JPanel listPanel = new JPanel();
            listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
            List<JCheckBox> boxes = new ArrayList<>();

            for (String itemName : items) {
                JCheckBox cb = new JCheckBox(itemName, targetList.contains(itemName));
                boxes.add(cb);
                listPanel.add(cb);
            }

            JScrollPane scrollPane = new JScrollPane(listPanel);
            scrollPane.setPreferredSize(new Dimension(300, 400));

            JButton applyBtn = new JButton("Применить");
            applyBtn.addActionListener(e -> {
                targetList.clear();
                for (JCheckBox cb : boxes) {
                    if (cb.isSelected()) {
                        targetList.add(cb.getText());
                    }
                }
                dialog.dispose();
                loadBooks();
            });

            JButton selectAllBtn = new JButton("Выбрать все");
            selectAllBtn.addActionListener(e -> {
                for (JCheckBox cb : boxes) cb.setSelected(true);
            });

            JButton clearAllBtn = new JButton("Снять все");
            clearAllBtn.addActionListener(e -> {
                for (JCheckBox cb : boxes) cb.setSelected(false);
            });

            JPanel buttonPanel = new JPanel(new FlowLayout());
            buttonPanel.add(selectAllBtn);
            buttonPanel.add(clearAllBtn);
            buttonPanel.add(applyBtn);

            dialog.add(scrollPane, BorderLayout.CENTER);
            dialog.add(buttonPanel, BorderLayout.SOUTH);
            dialog.pack();
            dialog.setLocationRelativeTo(this);
            dialog.setVisible(true);
        } catch (Exception e) {
            e.printStackTrace();
            JOptionPane.showMessageDialog(this, "Ошибка фильтров: " + e.getMessage());
        }
    }

    private void showBookDetails(Book book) {
        if (book == null) return;

        String details = String.format(
                "═══════════════════════════════════════════════════════════════\n" +
                        "ОСНОВНАЯ ИНФОРМАЦИЯ\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "Название: %s\n" +
                        "ISBN: %s\n" +
                        "Авторы: %s\n" +
                        "Жанры: %s\n" +
                        "Поджанры: %s\n" +
                        "Издатель: %s\n" +
                        "Год издания: %d\n" +
                        "Цена: %.2f руб.\n" +
                        "Возрастное ограничение: %d+\n" +
                        "\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "ТЕХНИЧЕСКИЕ ХАРАКТЕРИСТИКИ\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "Тип обложки: %s\n" +
                        "Количество страниц: %d\n" +
                        "Тираж: %d экз.\n" +
                        "Вес: %d г\n" +
                        "Размеры: %.1f × %.1f × %.1f см\n" +
                        "\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "ОПИСАНИЕ\n" +
                        "═══════════════════════════════════════════════════════════════\n" +
                        "%s",
                book.getBookName(),
                book.getIsbn(),
                book.getAuthorsList().isEmpty() ? "—" : book.getAuthorsList(),
                book.getGenresList().isEmpty() ? "—" : book.getGenresList(),
                book.getSubgenresList().isEmpty() ? "—" : book.getSubgenresList(),
                book.getPublisherName(),
                book.getPublicationYear(),
                book.getCost(),
                book.getAgeRestriction(),
                book.getTypeCover().equals("hardcover") ? "Твёрдая" : "Мягкая",
                book.getPageCount(),
                book.getPressrun(),
                book.getBookWeight(),
                book.getBookLength(), book.getBookWidth(), book.getBookThickness(),
                book.getBookDescription() != null && !book.getBookDescription().isEmpty()
                        ? book.getBookDescription() : "Описание отсутствует"
        );

        JTextArea textArea = new JTextArea(details);
        textArea.setEditable(false);
        textArea.setFont(new Font("Monospaced", Font.PLAIN, 12));
        textArea.setMargin(new Insets(10, 10, 10, 10));

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 550));

        JOptionPane.showMessageDialog(this, scrollPane, "Информация о книге", JOptionPane.INFORMATION_MESSAGE);
    }

    private void showCart() {
        if (cartMap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Корзина пуста");
            return;
        }

        List<CartItem> cartItems = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : cartMap.entrySet()) {
            Book book = tableModel.getBookByIsbn(entry.getKey());
            if (book != null) {
                cartItems.add(new CartItem(book, entry.getValue()));
            }
        }

        CartDialog dialog = new CartDialog(this, cartItems);
        dialog.setVisible(true);

        if (dialog.isConfirmed()) {
            proceedToCheckout(cartItems);
        }
    }

    private void checkout() {
        if (cartMap.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Корзина пуста. Добавьте книги в заказ.");
            return;
        }
        showCart();
    }

    private void proceedToCheckout(List<CartItem> cartItems) {
        try {
            List<Branch> branches = apiClient.getBranches();
            if (branches == null || branches.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Нет доступных филиалов");
                return;
            }

            Branch selectedBranch = (Branch) JOptionPane.showInputDialog(
                    this, "Выберите филиал для получения заказа:", "Выбор филиала",
                    JOptionPane.QUESTION_MESSAGE, null, branches.toArray(), branches.get(0));
            if (selectedBranch == null) return;

            BranchInventory inventory = apiClient.getBranchInventory(selectedBranch.getNumber());
            if (inventory == null) {
                JOptionPane.showMessageDialog(this, "Не удалось получить информацию о наличии книг в филиале");
                return;
            }

            List<OrderBook> orderBooks = new ArrayList<>();
            for (CartItem item : cartItems) {
                orderBooks.add(new OrderBook(item.getBook().getIsbn(), item.getQuantity()));
            }

            Map<String, Integer> missingQuantities = new HashMap<>();
            boolean allAvailable = inventory.checkAvailability(orderBooks, missingQuantities);

            String status = allAvailable ? "forming" : "in delivery";

            StringBuilder availabilityMessage = new StringBuilder();
            if (allAvailable) {
                availabilityMessage.append("Все книги есть в наличии!\n");
                availabilityMessage.append("Статус заказа: ФОРМИРУЕТСЯ\n");
                availabilityMessage.append("Книги будут списаны со склада автоматически.\n\n");
            } else {
                availabilityMessage.append("НЕ хватает книг:\n");
                for (Map.Entry<String, Integer> entry : missingQuantities.entrySet()) {
                    String isbn = entry.getKey();
                    int missing = entry.getValue();
                    int available = inventory.getTotalCopiesByIsbn(isbn);
                    int requested = 0;
                    for (OrderBook ob : orderBooks) {
                        if (ob.getIsbn().equals(isbn)) {
                            requested = ob.getCopiesCount();
                            break;
                        }
                    }
                    String bookName = isbn;
                    for (CartItem item : cartItems) {
                        if (item.getBook().getIsbn().equals(isbn)) {
                            bookName = item.getBook().getBookName();
                            break;
                        }
                    }
                    availabilityMessage.append(String.format("  • %s: нужно %d, в наличии %d (не хватает %d)\n",
                            bookName, requested, available, missing));
                }
                availabilityMessage.append("\nСтатус заказа: В ДОСТАВКЕ\n");
                availabilityMessage.append("Когда книги поступят в филиал, заказ будет обработан автоматически.\n\n");
            }

            String[] paymentMethods = {"Bank Card", "QR code"};
            String paymentMethod = (String) JOptionPane.showInputDialog(
                    this, availabilityMessage.toString() + "Выберите способ оплаты:", "Способ оплаты",
                    JOptionPane.QUESTION_MESSAGE, null, paymentMethods, paymentMethods[0]);
            if (paymentMethod == null) return;

            int totalCopies = cartItems.stream().mapToInt(CartItem::getQuantity).sum();
            if (totalCopies > 100) {
                JOptionPane.showMessageDialog(this,
                        "Превышен лимит: в одном заказе не более 100 книг.\n" +
                                "Сейчас в заказе: " + totalCopies + " книг.");
                return;
            }

            for (CartItem item : cartItems) {
                if (item.getQuantity() > 50) {
                    JOptionPane.showMessageDialog(this,
                            "Превышен лимит: одной книги не более 50 экземпляров.\n" +
                                    "Книга: " + item.getBook().getBookName() + "\n" +
                                    "Количество: " + item.getQuantity());
                    return;
                }
            }

            double totalCost = cartItems.stream().mapToDouble(CartItem::getSubtotal).sum();
            int confirm = JOptionPane.showConfirmDialog(this,
                    String.format("ПОДТВЕРЖДЕНИЕ ЗАКАЗА\n\n" +
                                    "Филиал: %s\n" +
                                    "Оплата: %s\n" +
                                    "Кол-во книг: %d\n" +
                                    "Итого: %.2f руб.\n\n" +
                                    "Статус: %s\n\n" +
                                    "Подтверждаете заказ?",
                            selectedBranch.getAddress(), paymentMethod, totalCopies, totalCost,
                            allAvailable ? "ФОРМИРУЕТСЯ" : "В ДОСТАВКЕ"),
                    "Подтверждение заказа", JOptionPane.YES_NO_OPTION);
            if (confirm != JOptionPane.YES_OPTION) return;

            CreateOrderResponse response = apiClient.createOrder(
                    phone, selectedBranch.getNumber(), paymentMethod,
                    totalCost, status, orderBooks);  // ← статус определен клиентом!

            if (response.isSuccess() && response.getOrderData() != null && response.getOrderData().getOrderId() != null) {
                JOptionPane.showMessageDialog(this,
                        response.getMessage() + "\n\n" +
                                "Номер заказа: " + response.getOrderData().getOrderId());

                // очищаем корзину
                cartMap.clear();
                updateCartButton();
                loadBooks();
            } else {
                JOptionPane.showMessageDialog(this, "Ошибка: " + response.getMessage());
            }

        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void showMyOrders() {
        try {
            List<Order> orders = apiClient.getClientOrders(phone);
            OrdersFrame ordersFrame = new OrdersFrame(apiClient, orders);
            ordersFrame.setVisible(true);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "Ошибка: " + e.getMessage());
        }
    }

    class BookTableModel extends AbstractTableModel {
        private List<Book> books = new ArrayList<>();
        private final String[] columns = {"✓", "Название", "Авторы", "Жанры", "Издатель",
                "Год", "Цена", "Возр.", "Кол-во"};  // 9 колонок

        public void setBooks(List<Book> books) {
            this.books = books;
            fireTableDataChanged();
        }

        public Book getBookAt(int row) {
            return books.get(row);
        }

        public Book getBookByIsbn(String isbn) {
            return books.stream().filter(b -> b.getIsbn().equals(isbn)).findFirst().orElse(null);
        }

        @Override
        public int getRowCount() { return books.size(); }

        @Override
        public int getColumnCount() { return columns.length; }

        @Override
        public String getColumnName(int col) { return columns[col]; }

        @Override
        public Class<?> getColumnClass(int col) {
            if (col == 0) return Boolean.class;  // чекбокс
            if (col == 8) return Integer.class;  // количество
            return String.class;
        }

        @Override
        public boolean isCellEditable(int row, int col) {
            return col == 0 || col == 8;  // чекбокс и количество
        }

        @Override
        public Object getValueAt(int row, int col) {
            Book book = books.get(row);
            switch (col) {
                case 0: return cartMap.containsKey(book.getIsbn());
                case 1: return book.getBookName();
                case 2: return truncate(book.getAuthorsList(), 35);
                case 3: return truncate(book.getGenresList(), 25);
                case 4: return book.getPublisherName();
                case 5: return book.getPublicationYear();
                case 6: return String.format("%.2f", book.getCost());
                case 7: return book.getAgeRestriction();
                case 8: return cartMap.getOrDefault(book.getIsbn(), 1);
                default: return "";
            }
        }

        private String truncate(String text, int maxLen) {
            if (text == null || text.isEmpty()) return "—";
            if (text.length() <= maxLen) return text;
            return text.substring(0, maxLen - 3) + "...";
        }

        @Override
        public void setValueAt(Object value, int row, int col) {
            Book book = books.get(row);
            if (col == 0) {
                boolean selected = (Boolean) value;
                if (selected) {
                    cartMap.put(book.getIsbn(), cartMap.getOrDefault(book.getIsbn(), 1));
                } else {
                    cartMap.remove(book.getIsbn());
                }
                updateCartButton();
                fireTableCellUpdated(row, col);
            } else if (col == 8) {
                int quantity = (Integer) value;
                if (quantity > 0 && quantity <= 50) {
                    cartMap.put(book.getIsbn(), quantity);
                } else if (quantity <= 0) {
                    cartMap.remove(book.getIsbn());
                } else {
                    JOptionPane.showMessageDialog(BookListFrame.this,
                            "Максимум 50 экземпляров одной книги");
                    fireTableCellUpdated(row, col);
                }
                updateCartButton();
                fireTableCellUpdated(row, col);
            }
        }
    }

    class QuantityEditor extends DefaultCellEditor {
        private JSpinner spinner;

        public QuantityEditor() {
            super(new JCheckBox());
            spinner = new JSpinner(new SpinnerNumberModel(1, 0, 50, 1));
            editorComponent = spinner;
        }

        @Override
        public Object getCellEditorValue() {
            return spinner.getValue();
        }

        @Override
        public Component getTableCellEditorComponent(JTable table, Object value,
                                                     boolean isSelected, int row, int column) {
            spinner.setValue(value != null ? value : 1);
            return spinner;
        }
    }
}