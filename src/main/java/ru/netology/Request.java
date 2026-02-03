package ru.netology;

import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URLEncodedUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

public class Request {
    private final String method;
    private final String path;
    private final String query;
    private final Map<String, List<String>> queryParams;
    private final Map<String, String> headers;
    private final InputStream body;

    public Request(String method, String path, String query, Map<String, String> headers, InputStream body) {
        this.method = method;
        this.path = path;
        this.query = query;
        this.headers = headers;
        this.body = body;

        this.queryParams = new HashMap<>();
        if (query != null && !query.isEmpty()) {
            List<NameValuePair> pairs = URLEncodedUtils.parse(query, StandardCharsets.UTF_8);
            for (NameValuePair pair : pairs) {
                queryParams.computeIfAbsent(pair.getName(), k -> new ArrayList<>()).add(pair.getValue());
            }
        }
    }

    /**
     * Парсит HTTP-запрос из входного потока.
     */
    public static Request parse(BufferedReader in, InputStream inputStream) throws IOException {
        String requestLine = in.readLine();
        if (requestLine == null || requestLine.isEmpty()) {
            return null;
        }

        String[] parts = requestLine.split(" ", 3);
        if (parts.length != 3) {
            return null;
        }

        String method = parts[0];
        String url = parts[1];

        // Разделяем путь и query
        String path;
        String query = null;
        int queryIndex = url.indexOf('?');
        if (queryIndex != -1) {
            path = url.substring(0, queryIndex);
            query = url.substring(queryIndex + 1);
        } else {
            path = url;
        }

        Map<String, String> headers = new HashMap<>();
        String line;
        while ((line = in.readLine()) != null && !line.trim().isEmpty()) {
            int colonIndex = line.indexOf(':');
            if (colonIndex > 0) {
                String key = line.substring(0, colonIndex).trim().toLowerCase();
                String value = line.substring(colonIndex + 1).trim();
                headers.put(key, value);
            }
        }

        return new Request(method, path, query, headers, inputStream);
    }

    public String getMethod() {
        return method;
    }

    public String getPath() {
        return path;
    }

    public String getQuery() {
        return query;
    }

    /**
     * Возвращает список значений параметра по имени.
     * Если параметр не найден — возвращает пустой список.
     */
    public List<String> getQueryParam(String name) {
        return queryParams.getOrDefault(name, Collections.emptyList());
    }

    /**
     * Возвращает все параметры запроса в виде map: имя -> список значений.
     */
    public Map<String, List<String>> getQueryParams() {
        return Collections.unmodifiableMap(queryParams);
    }

    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(headers);
    }

    public InputStream getBody() {
        return body;
    }
}