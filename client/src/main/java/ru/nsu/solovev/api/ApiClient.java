package ru.nsu.solovev.api;

import com.google.gson.JsonArray;
import com.google.gson.reflect.TypeToken;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import java.io.*;
import java.lang.reflect.Type;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import ru.nsu.solovev.models.*;

public class ApiClient {
    private static final String BASE_URL = "http://127.0.0.1:8000/api";
    private final Gson gson = new Gson();

    private String sendRequest(String endpoint, String method, String jsonBody) throws IOException {
        URL url = new URL(BASE_URL + endpoint);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod(method);
        conn.setRequestProperty("Content-Type", "application/json");
        conn.setRequestProperty("Accept", "application/json");
        conn.setDoOutput(jsonBody != null);

        if (jsonBody != null && !jsonBody.isEmpty()) {
            try (OutputStream os = conn.getOutputStream()) {
                byte[] input = jsonBody.getBytes(StandardCharsets.UTF_8);
                os.write(input, 0, input.length);
            }
        }

        int responseCode = conn.getResponseCode();
        InputStream is = (responseCode >= 200 && responseCode < 300)
                ? conn.getInputStream()
                : conn.getErrorStream();

        StringBuilder response = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                response.append(line);
            }
        }

        conn.disconnect();
        return response.toString();
    }

    public ApiResponse registerClient(String phone, String firstName, String lastName,
                                      String patronymic, String birthDate) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);
        if (firstName != null && !firstName.isEmpty()) json.addProperty("first_name", firstName);
        if (lastName != null && !lastName.isEmpty()) json.addProperty("last_name", lastName);
        if (patronymic != null && !patronymic.isEmpty()) json.addProperty("patronymic", patronymic);
        if (birthDate != null && !birthDate.isEmpty()) json.addProperty("birth_date", birthDate);

        String response = sendRequest("/client/register", "POST", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }

    public ApiResponse loginClient(String phone) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);

        String response = sendRequest("/client/login", "POST", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }

    public ApiResponse healthCheck() throws IOException {
        String response = sendRequest("/health", "GET", null);
        return gson.fromJson(response, ApiResponse.class);
    }

    public Client extractClientFromResponse(ApiResponse response) {
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return null;
        }

        JsonObject data = gson.toJsonTree(response.getData()).getAsJsonObject();
        String phone = getSafeString(data, "phone_number");
        String firstName = getSafeString(data, "first_name");
        String lastName = getSafeString(data, "last_name");
        String patronymic = getSafeString(data, "patronymic");
        String birthDate = getSafeString(data, "birth_date");

        return new Client(phone, firstName, lastName, patronymic, birthDate);
    }

    private String getSafeString(JsonObject obj, String key) {
        if (obj.has(key) && !obj.get(key).isJsonNull()) {
            return obj.get(key).getAsString();
        }
        return "";
    }

    public ApiResponse updateClient(String phone, String firstName, String lastName,
                                    String patronymic, String birthDate) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);
        json.addProperty("first_name", firstName);
        json.addProperty("last_name", lastName);
        json.addProperty("patronymic", patronymic);
        json.addProperty("birth_date", birthDate);

        String response = sendRequest("/client/update", "PUT", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }

    private void autoFillArray(JsonObject json, String key, List<String> list) {
        if (list != null && !list.isEmpty()) {
            JsonArray array = new JsonArray();
            for (String item : list) {
                array.add(item);
            }
            json.add(key, array);
        } else {
            json.add(key, new JsonArray());
        }
    }

    public List<Book> getBooks(String phone, String title, List<String> authors, List<String> genres, List<String> subgenres) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);

        if (title != null && !title.isEmpty()) json.addProperty("title", title);

        autoFillArray(json, "authors", authors);
        autoFillArray(json, "genres", genres);
        autoFillArray(json, "subgenres", subgenres);

        // Убедитесь, что путь совпадает с @app.route('/api/books')
        String response = sendRequest("/books", "POST", json.toString());
        ApiResponse apiResponse = gson.fromJson(response, ApiResponse.class);

        if (apiResponse.isSuccess() && apiResponse.getData() != null) {
            Type listType = new com.google.gson.reflect.TypeToken<List<Book>>(){}.getType();
            return gson.fromJson(gson.toJsonTree(apiResponse.getData()), listType);
        }
        return new java.util.ArrayList<>();
    }

    public ApiResponse getAllFilters() throws IOException {
        return gson.fromJson(sendRequest("/filters", "GET", null), ApiResponse.class);
    }

    public List<Branch> getBranches() throws IOException {
        String response = sendRequest("/branches", "GET", null);
        ApiResponse apiResponse = gson.fromJson(response, ApiResponse.class);

        if (apiResponse.isSuccess() && apiResponse.getData() != null) {
            Type listType = new TypeToken<List<Branch>>(){}.getType();
            return gson.fromJson(gson.toJsonTree(apiResponse.getData()), listType);
        }
        return new ArrayList<>();
    }


    public CreateOrderResponse createOrder(String customerPhone, int branchNumber,
                                           String paymentMethod, double totalCost,
                                           String status, List<OrderBook> books) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("customer_phone", customerPhone);
        json.addProperty("branch_number", branchNumber);
        json.addProperty("payment_method", paymentMethod);
        json.addProperty("total_cost", totalCost);
        json.addProperty("status", status);

        // Добавляем список книг
        JsonArray booksArray = new JsonArray();
        for (OrderBook book : books) {
            JsonObject bookJson = new JsonObject();
            bookJson.addProperty("isbn", book.getIsbn());
            bookJson.addProperty("copies_count", book.getCopiesCount());
            booksArray.add(bookJson);
        }
        json.add("books", booksArray);

        String response = sendRequest("/orders", "POST", json.toString());
        return gson.fromJson(response, CreateOrderResponse.class);
    }


    public List<Order> getClientOrders(String phone) throws IOException {
        String response = sendRequest("/client/" + phone + "/orders", "GET", null);
        ApiResponse apiResponse = gson.fromJson(response, ApiResponse.class);

        if (apiResponse.isSuccess() && apiResponse.getData() != null) {
            Type listType = new TypeToken<List<Order>>(){}.getType();
            return gson.fromJson(gson.toJsonTree(apiResponse.getData()), listType);
        }
        return new ArrayList<>();
    }

    public BranchInventory getBranchInventory(int branchNumber) throws IOException {
        String response = sendRequest("/branches/" + branchNumber + "/inventory", "GET", null);
        ApiResponse apiResponse = gson.fromJson(response, ApiResponse.class);

        if (apiResponse.isSuccess() && apiResponse.getData() != null) {
            Type type = new TypeToken<BranchInventory>(){}.getType();
            return gson.fromJson(gson.toJsonTree(apiResponse.getData()), type);
        }
        return null;
    }


    public ApiResponse loginEmployee(String phone) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);

        String response = sendRequest("/employee/login", "POST", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }


    public ApiResponse getEmployeeBranch(String phone) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("phone_number", phone);

        String response = sendRequest("/employee/branch", "POST", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }


    public Employee extractEmployeeFromResponse(ApiResponse response) {
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return null;
        }

        JsonObject data = gson.toJsonTree(response.getData()).getAsJsonObject();
        String phone = getSafeString(data, "phone_number");
        String firstName = getSafeString(data, "first_name");
        String lastName = getSafeString(data, "last_name");
        String patronymic = getSafeString(data, "patronymic");
        int branch = data.has("branch") && !data.get("branch").isJsonNull()
                ? data.get("branch").getAsInt() : 0;

        return new Employee(phone, firstName, lastName, patronymic, branch, null);
    }


    public Branch extractBranchFromResponse(ApiResponse response) {
        if (response == null || !response.isSuccess() || response.getData() == null) {
            return null;
        }

        JsonObject data = gson.toJsonTree(response.getData()).getAsJsonObject();
        int number = data.has("branch_number") ? data.get("branch_number").getAsInt() : 0;
        String address = getSafeString(data, "branch_address");

        return new Branch(number, address);
    }


    public List<Order> getBranchOrders(int branchNumber) throws IOException {
        String response = sendRequest("/branches/" + branchNumber + "/orders", "GET", null);
        ApiResponse apiResponse = gson.fromJson(response, ApiResponse.class);

        if (apiResponse.isSuccess() && apiResponse.getData() != null) {
            Type listType = new TypeToken<List<Order>>(){}.getType();
            return gson.fromJson(gson.toJsonTree(apiResponse.getData()), listType);
        }
        return new ArrayList<>();
    }


    public ApiResponse changeOrderStatus(int orderId, String employeePhone, String newStatus) throws IOException {
        JsonObject json = new JsonObject();
        json.addProperty("employee_phone", employeePhone);
        json.addProperty("new_status", newStatus);

        String response = sendRequest("/orders/" + orderId + "/status", "PUT", json.toString());
        return gson.fromJson(response, ApiResponse.class);
    }
}
