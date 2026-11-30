package org.delcom.ifs25051springbootcashflow.adapter.ai;

import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.delcom.ifs25051springbootcashflow.domain.repository.IFinanceAiService;

import org.springframework.util.StringUtils;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Adapter HTTP ke API OpenAI-compatible ({@code POST {endpoint}/chat/completions}).
 * Konfigurasi dari OPENAI_ENDPOINT / OPENAI_KEY / OPENAI_MODEL.
 * Model diminta mengembalikan JSON array {@code [{description, amount, type}]}.
 */
public class OpenAiFinanceService implements IFinanceAiService {

    static final String SYSTEM_PROMPT = """
            Kamu adalah asisten pencatat keuangan pribadi. Ubah catatan pengguna menjadi daftar transaksi.
            Balas HANYA dengan JSON array tanpa teks lain, tanpa markdown. Setiap elemen berbentuk:
            {"description": "keterangan singkat", "amount": 50000, "type": "INCOME"}
            Aturan: "amount" adalah bilangan bulat rupiah positif (contoh "35 ribu" = 35000, "5 juta" = 5000000).
            "type" hanya boleh "INCOME" (pemasukan) atau "EXPENSE" (pengeluaran).
            Jika tidak ada transaksi yang dapat dikenali, balas [].
            """;

    private final String endpoint;
    private final String apiKey;
    private final String model;
    private final HttpClient client;
    private final Duration timeout;

    public OpenAiFinanceService(String endpoint, String apiKey, String model) {
        this(endpoint, apiKey, model,
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build(),
                Duration.ofSeconds(60));
    }

    OpenAiFinanceService(String endpoint, String apiKey, String model, HttpClient client, Duration timeout) {
        this.endpoint = endpoint == null ? "" : endpoint.trim();
        this.apiKey = apiKey == null ? "" : apiKey.trim();
        this.model = model == null ? "" : model.trim();
        this.client = client;
        this.timeout = timeout;
    }

    @Override
    public List<AiGeneratedTransaction> generateTransactions(String prompt) throws ValidationException {
        if (endpoint.isEmpty() || apiKey.isEmpty() || model.isEmpty()) {
            throw new ValidationException("Layanan AI belum dikonfigurasi (OPENAI_ENDPOINT, OPENAI_KEY, OPENAI_MODEL)");
        }
        String body = buildRequestBody(model, prompt);
        HttpResponse<String> response;
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(StringUtils.trimTrailingCharacter(endpoint, '/') + "/chat/completions"))
                    .timeout(timeout)
                    .header("Content-Type", "application/json")
                    .header("Authorization", "Bearer " + apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                    .build();
            response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("OPENAI_ENDPOINT tidak valid", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ValidationException("Permintaan ke layanan AI dibatalkan", ex);
        } catch (IOException ex) {
            throw new ValidationException("Gagal menghubungi layanan AI", ex);
        }
        if (response.statusCode() / 100 != 2) {
            throw new ValidationException("Layanan AI menolak permintaan (HTTP " + response.statusCode() + ")");
        }
        return parseResponse(response.body());
    }

    /** Membuat body JSON permintaan chat completions. */
    static String buildRequestBody(String model, String prompt) {
        return "{\"model\":" + MiniJson.quote(model)
                + ",\"temperature\":0.2"
                + ",\"messages\":["
                + "{\"role\":\"system\",\"content\":" + MiniJson.quote(SYSTEM_PROMPT) + "},"
                + "{\"role\":\"user\",\"content\":" + MiniJson.quote(prompt) + "}"
                + "]}";
    }

    /** Mengambil teks jawaban model dari respons, lalu mem-parse array transaksinya. */
    static List<AiGeneratedTransaction> parseResponse(String responseBody) throws ValidationException {
        try {
            Object root = MiniJson.parse(responseBody);
            Object content = child(child(first(child(root, "choices")), "message"), "content");
            if (!(content instanceof String text)) {
                throw new ValidationException("Respons AI kosong");
            }
            return parseTransactions(text);
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Respons AI tidak dapat dibaca", ex);
        }
    }

    /** Mem-parse isi jawaban model (boleh dibungkus markdown) menjadi daftar transaksi. */
    static List<AiGeneratedTransaction> parseTransactions(String content) throws ValidationException {
        int start = content.indexOf('[');
        int end = content.lastIndexOf(']');
        if (start < 0 || end < start) {
            throw new ValidationException("Respons AI tidak berisi daftar transaksi");
        }
        Object parsed;
        try {
            parsed = MiniJson.parse(content.substring(start, end + 1));
        } catch (IllegalArgumentException ex) {
            throw new ValidationException("Daftar transaksi dari AI tidak dapat dibaca", ex);
        }
        List<AiGeneratedTransaction> result = new ArrayList<>();
        for (Object item : (List<?>) parsed) {
            toTransaction(item).ifPresent(result::add);
        }
        return result;
    }

    private static java.util.Optional<AiGeneratedTransaction> toTransaction(Object item) {
        if (!(item instanceof Map<?, ?> map)) {
            return java.util.Optional.empty();
        }
        Object description = map.get("description");
        long amount = toAmount(map.get("amount"));
        TransactionType type = toType(map.get("type"));
        if (!(description instanceof String text) || text.isBlank() || amount <= 0 || type == null) {
            return java.util.Optional.empty();
        }
        return java.util.Optional.of(new AiGeneratedTransaction(text.trim(), amount, type));
    }

    private static long toAmount(Object raw) {
        if (raw instanceof BigDecimal number) {
            return number.longValue();
        }
        if (raw instanceof String text) {
            String digits = text.replaceAll("\\D", "");
            return digits.isEmpty() || digits.length() > 18 ? 0 : Long.parseLong(digits);
        }
        return 0;
    }

    private static TransactionType toType(Object raw) {
        if (!(raw instanceof String text)) {
            return null;
        }
        return switch (text.trim().toUpperCase(Locale.ROOT)) {
            case "INCOME", "PEMASUKAN" -> TransactionType.INCOME;
            case "EXPENSE", "PENGELUARAN" -> TransactionType.EXPENSE;
            default -> null;
        };
    }

    private static Object child(Object node, String key) {
        return node instanceof Map<?, ?> map ? map.get(key) : null;
    }

    private static Object first(Object node) {
        return node instanceof List<?> list && !list.isEmpty() ? list.get(0) : null;
    }
}
