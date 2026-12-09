package com.roommate.Handlers;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpContext;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpPrincipal;

/**
 * A small in-memory stand-in for the JDK's HttpExchange, so handlers can be tested
 * without starting a real server. It feeds the handler a request and records the
 * status code, headers, and body the handler sends back.
 */
final class TestExchange extends HttpExchange {

    private final String method;
    private final URI uri;
    private final Headers requestHeaders = new Headers();
    private final Headers responseHeaders = new Headers();
    private final InputStream requestBody;
    private final ByteArrayOutputStream responseBody = new ByteArrayOutputStream();
    private final Map<String, Object> attributes = new HashMap<>();
    private int responseCode = -1;
    private boolean closed = false;

    /**
     * @param method HTTP method, e.g. "POST".
     * @param path   Request path, e.g. "/api/login".
     * @param body   Request body text (use "" for none).
     */
    TestExchange(String method, String path, String body) {
        this.method = method;
        this.uri = URI.create(path);
        this.requestBody = new ByteArrayInputStream(body.getBytes(StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------
    // Helpers used by the tests
    // ------------------------------------------------------------------

    /** Adds a Cookie request header, e.g. "sessionId=abc". */
    TestExchange withCookie(String cookie) {
        requestHeaders.add("Cookie", cookie);
        return this;
    }

    /** Adds any request header. */
    TestExchange withHeader(String name, String value) {
        requestHeaders.add(name, value);
        return this;
    }

    /** The status code the handler sent, or -1 if it never sent one. */
    int status() {
        return responseCode;
    }

    /** True once the handler called close(). */
    boolean isClosed() {
        return closed;
    }

    /** Everything the handler wrote to the response body. */
    String bodyText() {
        return responseBody.toString(StandardCharsets.UTF_8);
    }

    /** The response body parsed as a JSON object. */
    JsonObject json() {
        return JsonParser.parseString(bodyText()).getAsJsonObject();
    }

    /** The "message" field of a JSON response. */
    String message() {
        return json().get("message").getAsString();
    }

    /** First value of a response header, or null. */
    String responseHeader(String name) {
        return responseHeaders.getFirst(name);
    }

    /** All values of a response header, or null. */
    List<String> responseHeaderValues(String name) {
        return responseHeaders.get(name);
    }

    // ------------------------------------------------------------------
    // HttpExchange implementation
    // ------------------------------------------------------------------

    @Override
    public Headers getRequestHeaders() {
        return requestHeaders;
    }

    @Override
    public Headers getResponseHeaders() {
        return responseHeaders;
    }

    @Override
    public URI getRequestURI() {
        return uri;
    }

    @Override
    public String getRequestMethod() {
        return method;
    }

    @Override
    public HttpContext getHttpContext() {
        return null;
    }

    @Override
    public void close() {
        closed = true;
    }

    @Override
    public InputStream getRequestBody() {
        return requestBody;
    }

    @Override
    public OutputStream getResponseBody() {
        return responseBody;
    }

    @Override
    public void sendResponseHeaders(int rCode, long responseLength) throws IOException {
        this.responseCode = rCode;
    }

    @Override
    public InetSocketAddress getRemoteAddress() {
        return InetSocketAddress.createUnresolved("localhost", 0);
    }

    @Override
    public int getResponseCode() {
        return responseCode;
    }

    @Override
    public InetSocketAddress getLocalAddress() {
        return InetSocketAddress.createUnresolved("localhost", 8080);
    }

    @Override
    public String getProtocol() {
        return "HTTP/1.1";
    }

    @Override
    public Object getAttribute(String name) {
        return attributes.get(name);
    }

    @Override
    public void setAttribute(String name, Object value) {
        attributes.put(name, value);
    }

    @Override
    public void setStreams(InputStream i, OutputStream o) {
        // not needed in tests
    }

    @Override
    public HttpPrincipal getPrincipal() {
        return null;
    }
}
