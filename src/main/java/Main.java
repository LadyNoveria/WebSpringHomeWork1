import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;

public class Main {
    public static void main(String[] args) throws IOException {

        final var server = new Server();

        for (String path : Server.validPaths) {
            server.addHandler("GET", path, Main::handleFileRequest);
        }
        server.addHandler("POST", "/", Main::handlePostRequest);

        server.start();
    }

    private static void handlePostRequest(Request request, BufferedOutputStream responseStream) throws IOException {
        serveFile(responseStream, Path.of(".", "public", "sent-successfully.html"));
    }

    private static void handleFileRequest(Request request, BufferedOutputStream responseStream) throws IOException {
        final var filePath = Path.of(".", "public", request.getPath());
        serveFile(responseStream, filePath);
    }

    private static void serveFile(BufferedOutputStream responseStream, Path filePath) throws IOException {
        final var mimeType = Files.probeContentType(filePath);
        final var length = Files.size(filePath);

        responseStream.write((
                "HTTP/1.1 200 OK\r\n" +
                        "Content-Type: " + mimeType + "\r\n" +
                        "Content-Length: " + length + "\r\n" +
                        "Connection: close\r\n" +
                        "\r\n"
        ).getBytes());

        Files.copy(filePath, responseStream);
        responseStream.flush();
    }
}


