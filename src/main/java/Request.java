import lombok.Getter;
import lombok.Setter;
import org.apache.http.NameValuePair;
import utils.CommonUtil;

import java.io.BufferedOutputStream;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Getter
@Setter
public class Request {

    private static final String CONTENT_TYPE_HEADER = "Content-Type";
    private static final String FORM_URLENCODED = "application/x-www-form-urlencoded";
    private BufferedOutputStream out;
    private String httpMethod;
    private String path;
    private List<String> headers;
    private String body;
    private List<NameValuePair> queryParams;

    public Optional<NameValuePair> getQueryParam(String queryName) {
        return queryParams.stream()
                .filter(o ->
                        o.getName().equals(queryName)).findFirst();
    }

    public Map<String, List<String>> getPostParams() {
        return isFormUrlEncoded() ? parseFormUrlEncodedBody() : Collections.emptyMap();
    }

    public List<String> getPostParam(String name) {
        return isFormUrlEncoded()
                ? parseFormUrlEncodedBody().getOrDefault(name, Collections.emptyList())
                : Collections.emptyList();
    }

    public Optional<String> getContentType() {
        return CommonUtil.extractHeader(headers, CONTENT_TYPE_HEADER);
    }

    public boolean isFormUrlEncoded() {
        return getContentType()
                .filter(contentType -> contentType.startsWith(FORM_URLENCODED))
                .isPresent();
    }

    private Map<String, List<String>> parseFormUrlEncodedBody() {
        String decodedBody = URLDecoder.decode(body, StandardCharsets.UTF_8);
        var params = decodedBody.split("&");
        Map<String, List<String>> decoderParams = new HashMap<>();
        for (String param : params) {
            var tmp = param.split("=");
            decoderParams.computeIfAbsent(tmp[0], k -> new ArrayList<>()).add(tmp[1]);
        }

        return decoderParams;
    }
}
