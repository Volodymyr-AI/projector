package com.radicall.radsync.apiclient;

import com.google.gson.*;
import com.google.gson.reflect.TypeToken;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;
import com.radicall.radsync.logging.Log;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;

/**
 * @author Mark Custom Gson TypeAdapter for deserializing APIResponse objects.
 */
public class APIResponseTypeAdapter extends TypeAdapter<APIResponse> {

    private final Log log = new Log(APIResponseTypeAdapter.class);
    private final Gson gson = new Gson();
    private final Type mapType = new TypeToken<Map<String, Object>>() {
    }.getType();

    /**
     * Writes the APIResponse object to JSON.
     *
     * @param out The JsonWriter to write to.
     * @param value The APIResponse object to serialize.
     * @throws IOException If an I/O error occurs while writing JSON.
     */
    @Override
    public void write(JsonWriter out, APIResponse value) throws IOException {
        // Serializing APIResponse using Gson's default serialization
        gson.toJson(value, APIResponse.class, out);
    }

    /**
     * Reads JSON and deserializes it into an APIResponse object.
     *
     * @param in The JsonReader to read from.
     * @return The deserialized APIResponse object.
     * @throws IOException If an I/O error occurs while reading JSON.
     */
    @Override
    public APIResponse read(JsonReader in) throws IOException {
        JsonObject jsonObject = gson.fromJson(in, JsonObject.class);
        // Placeholder code for response code until properly implemented
        int code = 200;
        Map<String, Object> data = new HashMap<>();
        try {
            JsonObject dataObject = jsonObject.getAsJsonObject("data");
            for (Entry<String, JsonElement> entry : dataObject.entrySet()) {
                JsonElement element = entry.getValue();
                if (element.isJsonPrimitive()) {
                    JsonPrimitive primitive = element.getAsJsonPrimitive();
                    if (primitive.isNumber()) {
                        handleNumber(primitive, data, entry);
                    } else {
                        data.put(entry.getKey(), gson.fromJson(element, Object.class));
                    }
                } else {
                    data.put(entry.getKey(), gson.fromJson(element, mapType));
                }
            }
        } catch (java.lang.ClassCastException ex) {
            /**
             * @note this will generally error from the Heartbeat due to the
             * heartbeat not returning any items in the data array. current code
             * on the heartbeat as the time of writing is below:              <code>
             * return response()->success([], "User Heartbeat Created");
             * </code> the first param of the success function call has an empty
             * array, that's why this will error out on the heartbeat..... for
             * now.
             */
            log.warn(ex.getMessage());
        }

        // Construct and return the APIResponse
        return new APIResponse(code, data);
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
