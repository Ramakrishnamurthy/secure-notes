
package com.securenotes;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import java.time.Instant;
import java.util.Date;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

class AuthApiTest extends AbstractIntegrationTest {

    private final HttpClient client = HttpClient.newHttpClient();
    @LocalServerPort
    private int port;

    private String baseUrl() {
        return "http://localhost:" + port;
    }

    private HttpResponse<String> request(
            String method, String path, String token, String body)
            throws Exception {

        var builder = HttpRequest.newBuilder()
            .uri(URI.create(baseUrl() + path))
            .header("Content-Type", "application/json");

        if (token != null) {
            builder.header("Authorization", "Bearer " + token);
        }

        if (body != null) {
            builder.method(method, HttpRequest.BodyPublishers.ofString(body));
        } else {
            builder.method(method, HttpRequest.BodyPublishers.noBody());
        }

        return client.send(builder.build(),
            HttpResponse.BodyHandlers.ofString());
    }


@Test
void shouldRejectJwtWithTamperedSignature() throws Exception {
    String secret = "VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JTZWN1cmVOb3Rlcw==";

    var key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));

    String validToken = Jwts.builder()
        .subject("test-user")
        .signWith(key)
        .compact();

    String[] parts = validToken.split("\\.");
    String tamperedToken = parts[0] + "." + parts[1] + "." +
        (parts[2].charAt(0) == 'a' ? "b" : "a") + parts[2].substring(1);

    var response = request("GET", "/api/notes", tamperedToken, null);

    assertEquals(401, response.statusCode());
    assertTrue(response.body().contains("Invalid or expired JWT"));
}

    @Test
    void shouldPreserveHtmlLikeNoteContentAsPlainText() throws Exception {
        String email = "xss-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        var register = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));
        assertEquals(201, register.statusCode());

        var login = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));
        assertEquals(200, login.statusCode());

        String token = login.body().split("\"accessToken\":\"")[1].split("\"")[0];

        String payload = "<img src=x onerror=alert(1)>";

        var create = request("POST", "/api/notes", token,
            """
            {"key":"XSS test","value":"%s"}
            """.formatted(payload));

        assertEquals(201, create.statusCode());
        assertTrue(create.body().contains(payload));
    }

    @Test
    void shouldCompleteNotesCrudWorkflow() throws Exception {

        String email = "test-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        var register = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(201, register.statusCode());

        var login = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(200, login.statusCode());

        String token = login.body().split("\"accessToken\":\"")[1]
            .split("\"")[0];

        var create = request("POST", "/api/notes", token,
            """
            {"key":"Database","value":"PostgreSQL"}
            """);

        assertEquals(201, create.statusCode());

        String noteId = create.body().split("\"id\":\"")[1]
            .split("\"")[0];

        var list = request("GET", "/api/notes", token, null);
        assertEquals(200, list.statusCode());
        assertTrue(list.body().contains(noteId));

        var get = request("GET", "/api/notes/" + noteId, token, null);
        assertEquals(200, get.statusCode());

        var update = request("PUT", "/api/notes/" + noteId, token,
            """
            {"key":"Database","value":"PostgreSQL 17"}
            """);

        assertEquals(200, update.statusCode());
        assertTrue(update.body().contains("PostgreSQL 17"));

        var delete = request("DELETE", "/api/notes/" + noteId, token, null);
        assertEquals(204, delete.statusCode());

        var finalList = request("GET", "/api/notes", token, null);
        assertEquals(200, finalList.statusCode());
        assertFalse(finalList.body().contains(noteId));
    }

    @Test
    void shouldPreventUsersFromAccessingOtherUsersNotes() throws Exception {

        String password = "SecurePass123";
        String emailA = "user-a-" + System.nanoTime() + "@example.com";
        String emailB = "user-b-" + System.nanoTime() + "@example.com";

        for (String email : new String[]{emailA, emailB}) {
            assertEquals(201, request("POST", "/api/auth/register", null,
                """
                {"email":"%s","password":"%s"}
                """.formatted(email, password)).statusCode());
        }

        String tokenA = extractToken(emailA, password);
        String tokenB = extractToken(emailB, password);

        var created = request("POST", "/api/notes", tokenA,
            """
            {"key":"Private","value":"User A secret"}
            """);

        assertEquals(201, created.statusCode());

        String noteId = created.body().split("\"id\":\"")[1].split("\"")[0];

        var access = request("GET", "/api/notes/" + noteId, tokenB, null);

        assertEquals(404, access.statusCode());

        var notes = request("GET", "/api/notes", tokenB, null);
        assertEquals(200, notes.statusCode());
        assertFalse(notes.body().contains("User A secret"));
    }

    private String extractToken(String email, String password) throws Exception {
        var login = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(200, login.statusCode());
        return login.body().split("\"accessToken\":\"")[1].split("\"")[0];
    }


    @Test
    void shouldNormalizeEmailCaseDuringRegistrationAndLogin() throws Exception {
        String email = "MixedCase-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        var register = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(201, register.statusCode());

        var login = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email.toLowerCase(java.util.Locale.ROOT), password));

        assertEquals(200, login.statusCode());
    }

    @Test
    void shouldRejectDuplicateEmailWithDifferentCase() throws Exception {
        String email = "DuplicateCase-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        var first = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(201, first.statusCode());

        var duplicate = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email.toLowerCase(java.util.Locale.ROOT), password));

        assertEquals(409, duplicate.statusCode());
    }

    @Test
    void shouldNormalizeEmailWhitespaceDuringRegistrationAndLogin() throws Exception {
        String email = " whitespace-" + System.nanoTime() + "@example.com ";
        String password = "SecurePass123";

        var register = request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(201, register.statusCode());

        var login = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password));

        assertEquals(200, login.statusCode());
    }

    @Test
    void shouldReturnConflictWhenEmailAlreadyExists() throws Exception {
        String email = "duplicate-" + System.nanoTime() + "@example.com";
        String body = """
            {"email":"%s","password":"SecurePass123"}
            """.formatted(email);

        assertEquals(201, request("POST", "/api/auth/register", null, body).statusCode());
        var duplicate = request("POST", "/api/auth/register", null, body);
        assertEquals(409, duplicate.statusCode());
    }


    @Test
    void shouldReturnUnauthorizedWithoutToken() throws Exception {
        var response = request("GET", "/api/notes", null, null);
        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("").contains("application/json"));
        assertTrue(response.body().contains("Authentication required"));
    }

    @Test
    void shouldReturnUnauthorizedWithInvalidToken() throws Exception {
        var response = request("GET", "/api/notes", "invalid.jwt.token", null);
        assertEquals(401, response.statusCode());
        assertTrue(response.headers().firstValue("Content-Type").orElse("")
            .contains("application/json"));
        assertTrue(response.body().contains("status"));
        assertTrue(response.body().contains("Invalid or expired JWT"));
    }

    @Test
    void shouldReturnUnauthorizedForInvalidCredentials() throws Exception {
        String email = "invalid-" + System.nanoTime() + "@example.com";

        var response = request("POST", "/api/auth/login", null,
            """
            {"email":"%s","password":"WrongPassword123"}
            """.formatted(email));

        assertEquals(401, response.statusCode());
    }


    @Test
    void shouldReturnNotFoundForMissingNote() throws Exception {
        String email = "missing-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);
        var userCheck = request("GET", "/api/users/me", token, null);

        var response = request(
            "GET",
            "/api/notes/00000000-0000-0000-0000-000000000001",
            token,
            null
        );

        assertEquals(404, response.statusCode());
    }

    @Test
    void shouldReturnPaginatedNotes() throws Exception {
        String email = "pagination-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);

        for (int i = 1; i <= 5; i++) {
            var created = request("POST", "/api/notes", token,
                """
                {"key":"Note %d","value":"Value %d"}
                """.formatted(i, i));
            assertEquals(201, created.statusCode());
        }

        var response = request("GET", "/api/notes?page=0&size=2", token, null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"totalElements\":5"));
        assertTrue(response.body().contains("\"totalPages\":3"));
        assertTrue(response.body().contains("\"size\":2"));
    }

    @Test
    void shouldRejectInvalidPaginationParameters() throws Exception {
        String email = "invalid-page-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);

        assertEquals(400, request("GET", "/api/notes?page=-1", token, null).statusCode());
        assertEquals(400, request("GET", "/api/notes?size=0", token, null).statusCode());
        assertEquals(400, request("GET", "/api/notes?size=101", token, null).statusCode());
    }


    @Test
    void shouldRejectOversizedNoteValue() throws Exception {
        String email = "oversized-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);
        String oversizedValue = "x".repeat(10_001);
        String body = "{\"key\":\"Test\",\"value\":\"" + oversizedValue + "\"}";

        assertEquals(400, request("POST", "/api/notes", token, body).statusCode());
    }


    @Test
    void shouldRejectOversizedNoteKey() throws Exception {
        String email = "oversized-key-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);
        String oversizedKey = "k".repeat(201);
        String body = "{\"key\":\"" + oversizedKey + "\",\"value\":\"valid\"}";

        assertEquals(400, request("POST", "/api/notes", token, body).statusCode());
    }


    @Test
    void shouldRejectBlankNoteFields() throws Exception {
        String email = "blank-fields-" + System.nanoTime() + "@example.com";
        String password = "SecurePass123";

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());

        String token = extractToken(email, password);

        assertEquals(400, request("POST", "/api/notes", token,
            """
            {"key":"","value":"valid"}
            """).statusCode());

        assertEquals(400, request("POST", "/api/notes", token,
            """
            {"key":"valid","value":"   "}
            """).statusCode());
    }


    @Test
    void shouldAcceptPasswordAtBcryptByteLimit() throws Exception {
        String email = "bcrypt-72-" + System.nanoTime() + "@example.com";
        String password = "a".repeat(72);

        assertEquals(201, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());
    }

    @Test
    void shouldRejectPasswordOverBcryptByteLimit() throws Exception {
        String email = "bcrypt-73-" + System.nanoTime() + "@example.com";
        String password = "a".repeat(73);

        assertEquals(400, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());
    }

    @Test
    void shouldRejectPasswordExceeding72Utf8Bytes() throws Exception {
        String email = "bcrypt-utf8-" + System.nanoTime() + "@example.com";
        String password = "é".repeat(37); // 37 characters, 74 UTF-8 bytes

        assertEquals(400, request("POST", "/api/auth/register", null,
            """
            {"email":"%s","password":"%s"}
            """.formatted(email, password)).statusCode());
    }


    @Test
    void shouldReturnReadinessHealth() throws Exception {
        var response = client.send(
            HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/actuator/health/readiness"))
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"status\":\"UP\""));
    }

    @Test
    void shouldPreserveProvidedRequestId() throws Exception {
        String requestId = "integration-test-123";

        var response = client.send(
            HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/actuator/health"))
                .header("X-Request-ID", requestId)
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(200, response.statusCode());
        assertEquals(
            requestId,
            response.headers().firstValue("X-Request-ID").orElse(null)
        );
    }


    @Test
    void shouldExposeOpenApiDocumentation() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("Secure Notes API"));
        assertTrue(response.body().contains("/api/auth/register"));
        assertTrue(response.body().contains("/api/notes"));
    }

    @Test
    void shouldDocumentRequestAndResponseSchemas() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);
        String body = response.body();

        assertEquals(200, response.statusCode());

        for (String schema : new String[] {
                "RegisterRequest", "LoginRequest", "LoginResponse",
                "UserResponse", "NoteRequest", "NoteResponse"
        }) {
            assertTrue(body.contains("\"" + schema + "\""),
                "Missing OpenAPI schema: " + schema);
        }
    }

    @Test
    void shouldDocumentJwtBearerAuthentication() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);

        assertEquals(200, response.statusCode());
        assertTrue(response.body().contains("\"bearerAuth\""));
        assertTrue(response.body().contains("\"bearer\""));
        assertTrue(response.body().contains("\"JWT\""));
    }


    @Test
    void shouldRejectJwtSignedWithDifferentSecret() throws Exception {
        String differentSecret =
            "VGhpc0lzQVNvdGhlclNlY3JldEtleUZvclNlY3VyZU5vdGVz";

        var key = Keys.hmacShaKeyFor(
            Decoders.BASE64.decode(differentSecret)
        );

        String token = Jwts.builder()
            .subject("test-user")
            .signWith(key)
            .compact();

        var response = request("GET", "/api/notes", token, null);

        assertEquals(401, response.statusCode());
        assertTrue(response.body().contains("Invalid or expired JWT"));
    }


    @Test
    void shouldRejectMalformedAuthorizationHeader() throws Exception {
        var response = client.send(
            HttpRequest.newBuilder()
                .uri(URI.create(baseUrl() + "/api/notes"))
                .header("Authorization", "Basic invalid-token")
                .GET()
                .build(),
            HttpResponse.BodyHandlers.ofString()
        );

        assertEquals(401, response.statusCode());
    }


    @Test
    void shouldRejectJwtWithWrongIssuer() throws Exception {
        String secret = "VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JTZWN1cmVOb3Rlcw==";
        var key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        Instant now = Instant.now();

        String token = Jwts.builder()
            .issuer("untrusted-issuer")
            .audience().add("secure-notes-client").and()
            .subject("test-user")
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(300)))
            .signWith(key)
            .compact();

        var response = request("GET", "/api/notes", token, null);
        assertEquals(401, response.statusCode());
    }

    @Test
    void shouldRejectJwtWithWrongAudience() throws Exception {
        String secret = "VGhpc0lzQVNlY3VyZVRlc3RTZWNyZXRLZXlGb3JTZWN1cmVOb3Rlcw==";
        var key = Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret));
        Instant now = Instant.now();

        String token = Jwts.builder()
            .issuer("secure-notes-api")
            .audience().add("another-application").and()
            .subject("test-user")
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plusSeconds(300)))
            .signWith(key)
            .compact();

        var response = request("GET", "/api/notes", token, null);
        assertEquals(401, response.statusCode());
    }

}
