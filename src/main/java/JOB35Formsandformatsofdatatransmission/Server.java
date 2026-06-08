package JOB35Formsandformatsofdatatransmission;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {
    private final int port;
    private final List<String> validPaths;
    private ExecutorService threadPool;

    public Server(int port) {
        this.port = port;
        this.validPaths = List.of(
                "/index.html", "/spring.svg", "/spring.png",
                "/resources.html", "/styles.css", "/app.js",
                "/links.html", "/forms.html", "/classic.html",
                "/events.html", "/events.js"
        );
    }

    public void start() {
        threadPool = Executors.newFixedThreadPool(64);

        try (final var serverSocket = new ServerSocket(port)) {
            System.out.println("Сервер запущен на порту " + port);

            while (true) {
                final var socket = serverSocket.accept();
                threadPool.submit(() -> handleConnection(socket));
            }
        } catch (IOException e) {
            System.err.println("Ошибка сервера: " + e.getMessage());
        } finally {
            shutdown();
        }
    }

    private void shutdown() {
        if (threadPool != null) {
            threadPool.shutdown();
            try {
                if (!threadPool.awaitTermination(60, java.util.concurrent.TimeUnit.SECONDS)) {
                    threadPool.shutdownNow();
                }
            } catch (InterruptedException e) {
                threadPool.shutdownNow();
                Thread.currentThread().interrupt();
            }
        }
    }

    private void handleConnection(Socket socket) {
        try (
                var in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
                var out = new BufferedOutputStream(socket.getOutputStream())
        ) {
            final var requestLine = in.readLine();
            if (requestLine == null) return;

            HttpRequest request = new HttpRequest(requestLine);

            if (!request.getMethod().equals("GET")) {
                sendErrorResponse(out, 400, "Bad Request");
                return;
            }

            final var path = request.getPath();
            if (!validPaths.contains(path)) {
                sendErrorResponse(out, 404, "Not Found");
                return;
            }

            handleValidRequest(out, path, request.getQueryParams());
        } catch (IOException e) {
            System.err.println("Ошибка обработки подключения: " + e.getMessage());
        } finally {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Ошибка закрытия сокета: " + e.getMessage());
            }
        }
    }

    private void handleValidRequest(BufferedOutputStream out, String path, Map<String, String> queryParams) throws IOException {
        final var filePath = Path.of(".", "public", path);
        final var mimeType = Files.probeContentType(filePath);

        if (path.equals("/classic.html")) {
            handleClassicHtml(out, filePath, mimeType, queryParams);
        } else {
            handleStaticFile(out, filePath, mimeType);
        }
    }

    private void handleClassicHtml(BufferedOutputStream out, Path filePath, String mimeType, Map<String, String> queryParams) throws IOException {
        final var template = Files.readString(filePath);
        String timeValue = queryParams.getOrDefault("time", LocalDateTime.now().toString());

        final var content = template.replace("{time}", timeValue).getBytes();

        sendSuccessResponse(out, content, mimeType);
    }

    private void sendSuccessResponse(BufferedOutputStream out, byte[] content, String mimeType) throws IOException {
        out.write((
                "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: " + mimeType + "\r\n" +
                        "Content-Length: " + content.length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
        ).getBytes(StandardCharsets.UTF_8));
        out.write(content);
        out.flush();
    }

    private void handleStaticFile(BufferedOutputStream out, Path filePath, String mimeType) throws IOException {
        final var length = Files.size(filePath);

        final var responseHeaders = "HTTP/1.1 200 OK\r\n" +
                "Content-Type: " + mimeType + "\r\n" +
                "Content-Length: " + length + "\r\n" +
                "Connection: close\r\n" +
                "\r\n";

        out.write(responseHeaders.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        Files.copy(filePath, out);
        out.flush();
    }

    private void sendErrorResponse(BufferedOutputStream out, int statusCode, String reason) throws IOException {
        String response = "HTTP/1.1 " + statusCode + " " + reason + "\r\n" +
                "Content-Length: 0\r\n" +
                "Connection: close\r\n" +
                "\r\n";
        out.write(response.getBytes());
        out.flush();
    }
}