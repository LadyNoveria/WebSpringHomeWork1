import lombok.Getter;
import lombok.Setter;
import org.apache.http.NameValuePair;

import java.io.BufferedOutputStream;
import java.util.List;
import java.util.Optional;

@Getter
@Setter
public class Request {

    private BufferedOutputStream out;
    private String httpMethod;
    private String path;
    private List<String> headers;
    private String body;
    private List<NameValuePair> queryParams;

    public String getPathToFile() {
        return path.substring(0, path.indexOf("?"));
    }

    public Optional<NameValuePair> getQueryParam(String queryName) {
        return queryParams.stream()
                .filter(o ->
                        o.getName().equals(queryName)).findFirst();
    }
}
