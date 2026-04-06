package com.radicall.radsync.apiclient;

import java.io.File;
import java.io.IOException;
import java.util.Map;
import javax.net.ssl.SSLContext;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSyntaxException;
import com.radicall.radsync.logging.Log;
import java.security.KeyManagementException;
import java.security.NoSuchAlgorithmException;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map.Entry;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import okhttp3.Headers;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;

/**
 *
 * @author Mark
 */
public class APIClient {

    private final Log log = new Log(APIClient.class);
    private String apiKey = null;
    private final HttpUrl apiUrl;
    private final OkHttpClient httpClient;
    private final Gson gson;
    private Map<String, String> headers = new HashMap<>() {
        {
            put("Content-Type", "application/json");
            put("accept", "application/json");
        }
    };

    public APIClient(String apiUrl) {
        this(apiUrl, null);
    }

    public APIClient(String apiUrl, File crtFile) {
        this.apiUrl = HttpUrl.parse(apiUrl);
        this.gson = buildGson();
        this.httpClient = buildHttp(crtFile);
    }

    private OkHttpClient buildHttp(File crtFile) {
        OkHttpClient.Builder builder = new OkHttpClient.Builder();
        if (crtFile != null && crtFile.exists()) {
            try {
                // setup the SSLContext to ignore certificate errors
                SSLContext sslContext = SSLContext.getInstance("TLS");
                TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        @Override
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }

                        @Override
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {
                        }

                        @Override
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                        }
                    }
                };
                sslContext.init(null, trustAllCerts, new java.security.SecureRandom());
                builder.sslSocketFactory(sslContext.getSocketFactory(), (X509TrustManager) trustAllCerts[0]);
                builder.hostnameVerifier((hostname, session) -> true);
            } catch (NoSuchAlgorithmException | KeyManagementException ex) {
                log.error(ex.getMessage(), ex);
            }
        }
        return builder.build();
    }

    private Gson buildGson() {
        GsonBuilder gsonBuilder = new GsonBuilder();
        //gsonBuilder.registerTypeAdapter(APIResponse.class, new APIResponseTypeAdapter());
        return gsonBuilder.create();

    }

    public void setHeaders(Map<String, String> headers) {
        this.headers.putAll(headers);
    }

    public void setHeader(String key, String value) {
        this.headers.put(key, value);
    }

    public Map<String, String> getHeaders() {
        return Collections.unmodifiableMap(this.headers);
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /**
     * Send a GET request to the API endpoint
     *
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse get() throws IOException {
        return get(null);
    }

    /**
     * Send a GET request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse get(
            String endpoint
    ) throws IOException {
        return get(endpoint, new HashMap<>());
    }

    /**
     * Send a GET request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param requestHeaders the request headers, if the global headers are set,
     * this will be merged to the global header overriding if there is a
     * duplicate.
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse get(
            String endpoint,
            Map<String, String> requestHeaders
    ) throws IOException {
        Request request = buildRequest(endpoint, requestHeaders)
                .get()
                .build();
        Response response = httpClient.newCall(request).execute();
        return makeResponse(response);
    }

    /**
     * Send a Post request to the API endpoint
     *
     * @param data the json post body
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse post(Map<String, Object> data) throws IOException {
        return this.post(null, data);
    }

    /**
     * Send a POST request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param data the json post body
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse post(
            String endpoint,
            Map<String, Object> data
    ) throws IOException {
        return this.post(endpoint, data, new HashMap<>());
    }

    /**
     * Send a POST request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param data the json post body
     * @param requestHeaders the request headers, if the global headers are set,
     * this will be merged to the global header overriding if there is a
     * duplicate.
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse post(
            String endpoint,
            Map<String, Object> data,
            Map<String, String> requestHeaders
    ) throws IOException {
        RequestBody requestBody = buildRequestBody(data);
        Request request = buildRequest(endpoint, requestHeaders)
                .post(requestBody)
                .build();
        Response response = httpClient.newCall(request).execute();
        return makeResponse(response);

    }

    /**
     * Send PUT request to the API endpoint
     *
     * @param data the endpoint url
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse put(Map<String, Object> data) throws IOException {
        return this.put(null, data);
    }

    /**
     * Send PUT request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param data the json post body
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse put(
            String endpoint,
            Map<String, Object> data
    ) throws IOException {
        return this.put(endpoint, data, new HashMap<>());
    }

    /**
     * Send PUT request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param data the json post body
     * @param requestHeaders the request headers, if the global headers are set,
     * this will be merged to the global header overriding if there is a
     * duplicate.
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse put(
            String endpoint,
            Map<String, Object> data,
            Map<String, String> requestHeaders
    ) throws IOException {
        RequestBody requestBody = buildRequestBody(data);
        Request request = buildRequest(endpoint, requestHeaders)
                .put(requestBody)
                .build();
        Response response = httpClient.newCall(request).execute();
        return makeResponse(response);
    }

    /**
     * Send DELETE request to the API endpoint
     *
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse delete() throws IOException {
        return delete(null);
    }

    /**
     * Send DELETE request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse delete(
            String endpoint
    ) throws IOException {
        return delete(endpoint, new HashMap<>());
    }

    /**
     * Send DELETE request to the API endpoint
     *
     * @param endpoint the endpoint url
     * @param requestHeaders the request headers, if the global headers are set,
     * this will be merged to the global header overriding if there is a
     * duplicate.
     * @return APIResponse an instance of the APIResponse class
     * @throws IOException
     */
    public APIResponse delete(
            String endpoint,
            Map<String, String> requestHeaders
    ) throws IOException {
        Request request = buildRequest(
                endpoint,
                requestHeaders
        )
                .delete()
                .build();
        Response response = httpClient.newCall(request).execute();
        response.close();
        return makeResponse(response);
    }

    private Request.Builder buildRequest(
            String endpoint,
            Map<String, String> requestHeaders
    ) throws IOException {
        HttpUrl url = buildUrl(endpoint);
        Headers.Builder headerBuilder = new Headers.Builder();
        headers.putAll(requestHeaders);
        Map<String, String> fHeader = new HashMap<>();
        fHeader.putAll(headers);
        fHeader.putAll(requestHeaders);
        fHeader.forEach(headerBuilder::add);
        if (!fHeader.containsKey("Authorization") && apiKey != null) {
            headerBuilder.add("Authorization", apiKey);
        }
        return new Request.Builder().url(url).headers(
                headerBuilder.build()
        );
    }

    private HttpUrl buildUrl(String endpoint) throws IOException {
        if (endpoint != null && !endpoint.isEmpty() && !endpoint.isBlank()) {
            HttpUrl.Builder urlBuilder = apiUrl.newBuilder(endpoint);
            if (urlBuilder != null) {
                return urlBuilder.build();
            } else {
                throw new IOException("Invalid request URL");
            }
        } else {
            return this.apiUrl;
        }
    }

    private RequestBody buildRequestBody(Map<String, Object> data) {
        MediaType JSON = MediaType.get("application/json; charset=utf-8");
        String jsonStr = gson.toJson(data);
        return RequestBody.create(jsonStr, JSON);
    }

    private APIResponse makeResponse(Response response) throws IOException {
         // Retrieve the body of the response
        ResponseBody responseBody = response.body();
    
        // If the response body is null, return an empty APIResponse with the response code
        if (responseBody == null) {
            return new APIResponse(response.code(), new HashMap<>());
        }

        // Get the content type of the response (e.g., application/json)
        MediaType contentType = responseBody.contentType();
        // Convert the response body into a string for further processing
        String bodyString = responseBody.string();
        APIResponse apiResponse;
    
        // Check if the response is in JSON format
        if (contentType != null && contentType.toString().contains("application/json")) {
            try {
                // Parse the JSON response body into a JsonObject
                JsonObject jsonObject = gson.fromJson(bodyString, JsonObject.class);
                
                // Retrieve the 'data' field from the JSON object (if it exists)
                JsonElement dataElement = jsonObject.has("data") ? jsonObject.get("data") : null;
                // Initialize an empty map to hold the data
                Map<String, Object> data = new HashMap<>();
                
                // If the 'data' field exists, process each key-value pair
                if (dataElement != null && dataElement.isJsonObject()) {
                    JsonObject dataObject = dataElement.getAsJsonObject();
                    // Iterate through each entry in the 'data' object
                    for (Entry<String, JsonElement> entry : dataObject.entrySet()) {
                        JsonElement element = entry.getValue();
                        // Check if the value is a primitive (string, number, etc.)
                        if (element.isJsonPrimitive()) {
                        JsonPrimitive primitive = element.getAsJsonPrimitive();
                            // If the value is a number, handle it accordingly
                            if (primitive.isNumber()) {
                                handleNumber(primitive, data, entry);
                            } else {
                                // Otherwise, just deserialize the primitive value as an object
                                data.put(entry.getKey(), gson.fromJson(element, Object.class));
                            }
                        } else {
                            // If the value is a complex object (not a primitive), deserialize it as a Map
                            data.put(entry.getKey(), gson.fromJson(element, Map.class));  // Десеріалізація в Map
                        }
                    }
                }
                else {
                    // Fallback: If no readable data object - use the response body itself as data
                    data = gson.fromJson(jsonObject, Map.class);
                }

                // Retrieve the HTTP status code from the response and create a new APIResponse
                int code = response.code();
                apiResponse = new APIResponse(code, data);

            } catch (JsonSyntaxException e) {
                // If the JSON is malformed, return an empty response with the code
                return new APIResponse(response.code(), new HashMap<>());
            }
        } else {
            // If the response is not JSON, treat it as a plain message
            Map<String, Object> data = new HashMap<>();
            data.put("message", bodyString); // Add the raw response body as the message
            apiResponse = new APIResponse(response.code(), data);
        }
    
        // Set the HTTP status code on the APIResponse object
        apiResponse.setCode(response.code());
        // Return the populated APIResponse
        return apiResponse;
    }
    
    /**
     * Handles if primitive is a number, it will then try to figure out if the
     * value is an integer or a float/double it will convert it accordingly.
     *
     * @param primitive the primitive type of the current data
     * @param data the response data Map
     * @param entry the current response entry being inspected
     */
    private void handleNumber(JsonPrimitive primitive, Map<String, Object> data, Entry<String, JsonElement> entry) {
        double value = primitive.getAsDouble();
        String key = entry.getKey();
        if (value == Math.floor(value) && value <= Integer.MAX_VALUE && value >= Integer.MIN_VALUE) {
            int intValue = primitive.getAsInt();
            data.put(key, intValue);
        } else {
            data.put(key, value);
        }
    }
}
