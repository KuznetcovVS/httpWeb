package ru.netology;

import java.io.BufferedOutputStream;
import java.io.IOException;
import java.util.Map;

public class Main {
  public static void main(String[] args) {
    final var server = new Server();

    // Обработчик GET /messages
    server.addHandler("GET", "/messages", (request, responseStream) -> {
      try {
        String responseBody = "<html><body><h1>GET /messages</h1></body></html>";
        byte[] bytes = responseBody.getBytes();
        responseStream.write((
                "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: text/html\r\n" +
                        "Content-Length: " + bytes.length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
        ).getBytes());
        responseStream.write(bytes);
        responseStream.flush();
      } catch (IOException e) {
        System.err.println("Ошибка при обработке GET /messages: " + e.getMessage());
      }
    });

    // Обработчик POST /messages
    server.addHandler("POST", "/messages", (request, responseStream) -> {
      try {
        Map<String, String> headers = request.getHeaders();
        long contentLength = Long.parseLong(headers.getOrDefault("content-length", "0"));

        byte[] bodyBytes = new byte[(int) contentLength];
        try (var inputStream = request.getBody()) {
          int totalRead = 0;
          int bytesRead;
          while (totalRead < contentLength && (bytesRead = inputStream.read(bodyBytes, totalRead, (int) (contentLength - totalRead))) != -1) {
            totalRead += bytesRead;
          }
        }

        System.out.println("Получено тело: " + new String(bodyBytes));

        responseStream.write((
                "HTTP/1.1 201 Created\r\n" +
                        "Content-Length: 0\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
        ).getBytes());
        responseStream.flush();
      } catch (IOException e) {
        System.err.println("Ошибка при обработке POST /messages: " + e.getMessage());
      }
    });

    // Запуск сервера
    try {
      server.start(9999);
    } catch (IOException e) {
      System.err.println("Сервер не может быть запущен: " + e.getMessage());
      e.printStackTrace();
    }
  }
}