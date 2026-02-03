package ru.netology;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class Server {
    private final Map<String, Map<String, Handler>> handlers = new ConcurrentHashMap<>();
    private final List<String> validPaths = List.of(
            "/index.html", "/spring.svg", "/spring.png", "/resources.html",
            "/styles.css", "/app.js", "/links.html", "/forms.html",
            "/classic.html", "/events.html", "/events.js"
    );
    private final ExecutorService threadPool = Executors.newFixedThreadPool(64);
    private ServerSocket serverSocket;

    public void addHandler(String method, String path, Handler handler) {
        handlers.computeIfAbsent(method, k -> new ConcurrentHashMap<>()).put(path, handler);
    }

    public void start(int port) throws IOException {
        serverSocket = new ServerSocket(port);
        System.out.println("Server started on port " + port);

        while (!serverSocket.isClosed()) {
            try {
                Socket socket = serverSocket.accept();
                threadPool.execute(() -> handleConnection(socket));
            } catch (IOException e) {
                if (!serverSocket.isClosed()) {
                    System.err.println("Ошибка при подключении клиента: " + e.getMessage());
                }
            }
        }
    }

    private void handleConnection(Socket socket) {
        try (
                socket;
                BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                BufferedOutputStream out = new BufferedOutputStream(socket.getOutputStream())
        ) {
            Request request = Request.parse(in, socket.getInputStream());
            if (request == null) {
                sendErrorResponse(out, 400, "Bad Request");
                return;
            }

            String method = request.getMethod();
            String path = request.getPath();


            Handler handler = null;
            Map<String, Handler> methodHandlers = handlers.get(method);
            if (methodHandlers != null) {
                handler = methodHandlers.get(path);
            }

            if (handler != null) {
                handler.handle(request, out);
                return;
            }

            if (!"GET".equals(method)) {
                sendErrorResponse(out, 405, "Method Not Allowed");
                return;
            }

            if (!validPaths.contains(path)) {
                sendErrorResponse(out, 404, "Not Found");
                return;
            }

            Path filePath = Path.of(".", "public", path);
            if (!Files.exists(filePath)) {
                sendErrorResponse(out, 404, "Not Found");
                return;
            }

            String mimeType = Files.probeContentType(filePath);
            long length = Files.size(filePath);

            if (path.equals("/classic.html")) {
                String template = Files.readString(filePath);
                String content = template.replace("{time}", LocalDateTime.now().toString());
                byte[] bytes = content.getBytes();
                out.write((
                        "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: " + mimeType + "\r\n" +
                                "Content-Length: " + bytes.length + "\r\n" +
                                "Connection: close\r\n" +
                                "\r\n"
                ).getBytes());
                out.write(bytes);
            } else {
                out.write((
                        "HTTP/1.1 200 OK\r\n" +
                                "Content-Type: " + mimeType + "\r\n" +
                                "Content-Length: " + length + "\r\n" +
                                "Connection: close\r\n" +
                                "\r\n"
                ).getBytes());
                Files.copy(filePath, out);
            }
            out.flush();
        } catch (IOException e) {
            System.err.println("Ошибка при обработке подключения: " + e.getMessage());
        }
    }

    private void sendErrorResponse(BufferedOutputStream out, int code, String message) throws IOException {
        String response = "HTTP/1.1 " + code + " " + message + "\r\n" +
                "Content-Length: 0\r\n" +
                "Connection: close\r\n" +
                "\r\n";
        out.write(response.getBytes());
        out.flush();
    }

    public void stop() throws IOException {
        if (serverSocket != null && !serverSocket.isClosed()) {
            serverSocket.close();
        }
        threadPool.shutdown();
        try {
            if (!threadPool.awaitTermination(5, TimeUnit.SECONDS)) {
                threadPool.shutdownNow();
            }
        } catch (InterruptedException e) {
            threadPool.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}