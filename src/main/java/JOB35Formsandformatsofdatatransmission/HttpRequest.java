package JOB35Formsandformatsofdatatransmission;

import org.apache.http.NameValuePair;
import org.apache.http.client.utils.URLEncodedUtils;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class HttpRequest {
    private final String method;
    private final String path;
    private final Map<String, String> queryParams;

    public HttpRequest(String requestLine) {
        String[] parts = requestLine.split(" ");
        this.method = parts[0];
        this.path = parsePath(parts[1]);
        this.queryParams = parseQueryParams(parts[1]);
    }

    private String parsePath(String fullPath) {
        int queryIndex = fullPath.indexOf('?');
        if (queryIndex == -1) {
            return fullPath;
        }
        return fullPath.substring(0, queryIndex);
    }

    private Map<String, String> parseQueryParams(String fullPath) {
        int queryIndex = fullPath.indexOf('?');
        if (queryIndex == -1 || queryIndex == fullPath.length() - 1) {
            return Map.of();
        }

        String queryString = fullPath.substring(queryIndex + 1);
        List<NameValuePair> params = URLEncodedUtils.parse(queryString, StandardCharsets.UTF_8);

        return params.stream()
                .collect(Collectors.toMap(
                        NameValuePair::getName,
                        NameValuePair::getValue,
                        (existing, replacement) -> replacement
                ));
    }

    public String getPath() {
        return path;
    }

    public String getQueryParam(String name) {
        return queryParams.get(name);
    }

    public Map<String, String> getQueryParams() {
        return Map.copyOf(queryParams);
    }

    public String getMethod() {
        return method;
    }
}