import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URLEncodedUtils;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class ClientHandler implements Runnable {

    private final Socket socket;
    private final Server server;
    private final List<String> allowedMethods = List.of("GET", "POST");

    public ClientHandler(Socket socket, Server server) {
        this.socket = socket;
        this.server = server;
    }

    @Override
    public void run() {
        try (socket;
             final var in = new BufferedInputStream(socket.getInputStream());
             final var out = new BufferedOutputStream(socket.getOutputStream())) {

            Request request = new Request();
            final var limit = 4096;
            in.mark(limit);
            final var buffer = new byte[limit];
            final var read = in.read(buffer);

            final var requestLineDelimiter = new byte[]{'\r', '\n'};
            final var requestLineEnd = indexOf(buffer, requestLineDelimiter, 0, read);
            final var requestLine = new String(Arrays.copyOf(buffer, requestLineEnd)).split(" ");

            if (requestLine.length != 3) {
                badRequest(out);
                return;
            }

            final var method = requestLine[0];
            if (!allowedMethods.contains(method)) {
                badRequest(out);
                return;
            }
            System.out.println("Method: " + method);
            request.setHttpMethod(method);

            final var path = requestLine[1];
            System.out.println("Path: " + path);

            if (!path.startsWith("/")) {
                System.out.println(path + " не начинается с /");
                badRequest(out);
                return;
            }

            String requestPath = getRequestPath(path);
            System.out.println("Request path: " + requestPath);

            if (!Server.validPaths.contains(requestPath)) {
                System.out.println(requestPath + " не содержит разрешенные пути");
                badRequest(out);
                return;
            }

            System.out.println("Path: " + requestPath);
            request.setPath(requestPath);
            final var query = getQuery(path);
            System.out.println("Query: " + query);;
            request.setQueryParams(query);

            //Ищем хедеры
            final var headersDelimiter = new byte[]{'\r', '\n', '\r', '\n'};
            final var headersStart = requestLineEnd + requestLineDelimiter.length;
            final var headersEnd = indexOf(buffer, headersDelimiter, headersStart, read);
            if (headersEnd == -1) {
                badRequest(out);
                return;
            }

            in.reset();
            in.skip(headersStart);
            final var headersBytes = in.readNBytes(headersEnd - headersStart);
            final var headers = Arrays.asList(new String(headersBytes).split("\r\n"));
            System.out.println("Headers: " + headers);
            request.setHeaders(headers);
            //Тело запроса
            if (!method.equals(allowedMethods.get(0))) {
                in.skip(headersDelimiter.length);
                final var contentLength = extractHeader(headers, "Content-Length");
                if (contentLength.isPresent()) {
                    final var length = Integer.parseInt(contentLength.get());
                    final var bodyBytes = in.readNBytes(length);
                    final var body = new String(bodyBytes);
                    System.out.println("Body: " + body);
                    request.setBody(body);
                }
            }

            Map<String, Handler> map = server.handlers.get(request.getHttpMethod());
            System.out.println(server.handlers);
            if (map == null || map.get(request.getPath()) == null) {
                badRequest(out);
                return;
            }
            try {
                Handler handler = map.get(request.getPath());
                handler.handle(request, out);
            } catch (IOException e) {
                System.err.println("Client processing error: " + e.getMessage());
            }

        } catch (IOException e) {
            System.err.println("Client processing error: " + e.getMessage());
        }
    }

    private void badRequest(BufferedOutputStream out) {
        try {
            out.write((
                    "HTTP/1.1 400 Bad Request\r\n" +
                            "Content-Length: 0\r\n" +
                            "Connection: close\r\n" +
                            "\r\n"
            ).getBytes());
            out.flush();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private int indexOf(byte[] array, byte[] target, int start, int max) {
        outer:
        for (int i = start; i < max - target.length + 1; i++) {
            for (int j = 0; j < target.length; j++) {
                if (array[i + j] != target[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    private Optional<String> extractHeader(List<String> headers, String headerName) {
        return headers.stream()
                .filter(o -> o.startsWith(headerName))
                .map(o -> o.substring(o.indexOf(" ")))
                .map(String::trim)
                .findFirst();
    }

    private String getRequestPath(String path) {
        return path.contains("?") ? path.substring(0, path.indexOf("?")) : path;
    }

    private List<NameValuePair> getQuery(String path) {
        List<NameValuePair> params = new ArrayList<>();
        int index = path.indexOf("?");
        if (index >= 0) {
            var query = path.substring(index);
            params = URLEncodedUtils.parse(query, StandardCharsets.UTF_8);
        }
        return params;
    }
}
