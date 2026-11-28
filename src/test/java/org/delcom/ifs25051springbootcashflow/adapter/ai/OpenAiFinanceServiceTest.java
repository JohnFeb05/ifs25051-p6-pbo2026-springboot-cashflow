package org.delcom.ifs25051springbootcashflow.adapter.ai;

import com.sun.net.httpserver.HttpServer;
import org.delcom.ifs25051springbootcashflow.domain.entity.AiGeneratedTransaction;
import org.delcom.ifs25051springbootcashflow.domain.entity.TransactionType;
import org.delcom.ifs25051springbootcashflow.domain.exception.ValidationException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OpenAiFinanceServiceTest {

    private HttpServer server;
    private int status;
    private String responseBody;
    private final AtomicReference<String> lastAuth = new AtomicReference<>();
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        status = 200;
        responseBody = "";
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/chat/completions", exchange -> {
            lastAuth.set(exchange.getRequestHeaders().getFirst("Authorization"));
            lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            byte[] bytes = responseBody.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private String endpoint() {
        return "http://127.0.0.1:" + server.getAddress().getPort() + "/v1";
    }

    private static String completion(String content) {
        return "{\"choices\":[{\"message\":{\"content\":" + MiniJson.quote(content) + "}}]}";
    }

    @Test
    void requiresAllConfiguration() {
        assertThrows(ValidationException.class, () -> new OpenAiFinanceService("", "k", "m").generateTransactions("x"));
        assertThrows(ValidationException.class, () -> new OpenAiFinanceService("e", " ", "m").generateTransactions("x"));
        assertThrows(ValidationException.class, () -> new OpenAiFinanceService("e", "k", "").generateTransactions("x"));
        assertThrows(ValidationException.class, () -> new OpenAiFinanceService(null, null, null).generateTransactions("x"));
    }

    @Test
    void sendsRequestAndParsesFencedJsonResponse() throws Exception {
        responseBody = completion("```json\n[{\"description\":\"Gaji\",\"amount\":5000000,\"type\":\"INCOME\"}]\n```");
        OpenAiFinanceService service = new OpenAiFinanceService(endpoint() + "//", "secret", "gpt-x");
        List<AiGeneratedTransaction> result = service.generateTransactions("gaji 5 juta");
        assertEquals(List.of(new AiGeneratedTransaction("Gaji", 5_000_000L, TransactionType.INCOME)), result);
        assertEquals("Bearer secret", lastAuth.get());
        assertTrue(lastBody.get().contains("\"model\":\"gpt-x\""));
        assertTrue(lastBody.get().contains("gaji 5 juta"));
    }

    @Test
    void rejectsNon2xxStatus() {
        status = 500;
        OpenAiFinanceService service = new OpenAiFinanceService(endpoint(), "k", "m");
        ValidationException ex = assertThrows(ValidationException.class, () -> service.generateTransactions("x"));
        assertTrue(ex.getMessage().contains("500"));
    }

    @Test
    void rejectsInvalidEndpointAndUnreachableHost() {
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("http://[bad", "k", "m").generateTransactions("x"));
        assertThrows(ValidationException.class,
                () -> new OpenAiFinanceService("http://127.0.0.1:1", "k", "m").generateTransactions("x"));
    }

    @Test
    void interruptedRequestKeepsInterruptFlag() {
        OpenAiFinanceService service = new OpenAiFinanceService(endpoint(), "k", "m");
        Thread.currentThread().interrupt();
        try {
            assertThrows(ValidationException.class, () -> service.generateTransactions("x"));
            assertTrue(Thread.currentThread().isInterrupted());
        } finally {
            Thread.interrupted();
        }
    }

    @Test
    void parseResponseHandlesBrokenStructures() {
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseResponse("not json"));
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseResponse("[]"));
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseResponse("{\"choices\":[]}"));
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseResponse("{\"choices\":\"x\"}"));
        assertThrows(ValidationException.class,
                () -> OpenAiFinanceService.parseResponse("{\"choices\":[{\"message\":{\"content\":null}}]}"));
    }

    @Test
    void parseTransactionsRejectsTextWithoutValidArray() {
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseTransactions("tidak ada array"));
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseTransactions("] lalu ["));
        assertThrows(ValidationException.class, () -> OpenAiFinanceService.parseTransactions("[abc]"));
    }

    @Test
    void parseTransactionsKeepsOnlyValidItemsAndNormalizesFields() throws Exception {
        String content = "Berikut: [5, "
                + "{\"description\":\"A\",\"amount\":\"Rp 35.000\",\"type\":\"pemasukan\"},"
                + "{\"description\":\" B \",\"amount\":12.9,\"type\":\" expense \"},"
                + "{\"description\":\"C\",\"amount\":1,\"type\":\"PENGELUARAN\"},"
                + "{\"description\":\"D\",\"amount\":\"abc\",\"type\":\"INCOME\"},"
                + "{\"description\":\"E\",\"amount\":\"1234567890123456789\",\"type\":\"INCOME\"},"
                + "{\"description\":\"F\",\"amount\":true,\"type\":\"INCOME\"},"
                + "{\"description\":7,\"amount\":1,\"type\":\"INCOME\"},"
                + "{\"description\":\"  \",\"amount\":1,\"type\":\"INCOME\"},"
                + "{\"description\":\"G\",\"amount\":0,\"type\":\"INCOME\"},"
                + "{\"description\":\"H\",\"amount\":1,\"type\":\"LAIN\"},"
                + "{\"description\":\"I\",\"amount\":1,\"type\":3}] selesai";
        List<AiGeneratedTransaction> result = OpenAiFinanceService.parseTransactions(content);
        assertEquals(List.of(
                new AiGeneratedTransaction("A", 35_000L, TransactionType.INCOME),
                new AiGeneratedTransaction("B", 12L, TransactionType.EXPENSE),
                new AiGeneratedTransaction("C", 1L, TransactionType.EXPENSE)), result);
    }

    @Test
    void buildRequestBodyEscapesPrompt() {
        String body = OpenAiFinanceService.buildRequestBody("m", "baris \"satu\"\nbaris dua");
        assertTrue(body.contains("\"model\":\"m\""));
        assertTrue(body.contains("baris \\\"satu\\\"\\nbaris dua"));
    }
}
