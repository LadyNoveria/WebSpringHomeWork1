package utils;

import java.util.List;
import java.util.Optional;

public class CommonUtil {

    public static Optional<String> extractHeader(List<String> headers, String headerName) {
        return headers.stream()
                .filter(o -> o.startsWith(headerName))
                .map(o -> o.substring(o.indexOf(" ")))
                .map(String::trim)
                .findFirst();
    }
}