package com.radicall.radsync.serializer;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;
import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;

/**
 * GsonSerializer is a custom serializer and deserializer for Gson. It allows
 * you to serialize Java objects to JSON elements and deserialize JSON elements
 * back to Java objects with specific handling for Date and Integer values.
 *
 * This class implements both JsonSerializer<Object> and
 * JsonDeserializer<Object> interfaces to provide custom serialization and
 * deserialization behavior for Date and Integer values.
 */
public class GsonSerializer implements JsonSerializer<Object>, JsonDeserializer<Object> {

    private static final SimpleDateFormat outputDateFormat = new SimpleDateFormat("yyyy-MM-dd");

    /**
     * Serializes a Java object to a JSON element. This method handles Date and
     * Integer objects specifically.
     *
     * @param src The object to be serialized.
     * @param typeOfSrc The type of the source object.
     * @param context The JsonSerializationContext, used for default
     * serialization.
     * @return A JsonElement representing the serialized object.
     */
    @Override
    public JsonElement serialize(Object src, Type typeOfSrc, JsonSerializationContext context) {

        // If the object is a Date, we want to format it according to our dateFormat.
        if (src instanceof Date date) {
            // Return the formatted date as a JsonPrimitive.
            return new JsonPrimitive(outputDateFormat.format(date));
        }

        // If the object is an Integer, we want to keep it as an integer in the JSON.
        if (src instanceof Integer integer) {
            // Return the integer as a JsonPrimitive.
            return new JsonPrimitive(integer);
        }

        // If the object is neither a Date nor an Integer, serialize it using the default serializer.
        return context.serialize(src);
    }

    /**
     * Deserializes a JSON element to a Java object. This method handles numbers
     * specifically to prevent automatic conversion to double.
     *
     * @param json The JSON element to be deserialized.
     * @param typeOfT The type of the target object.
     * @param context The JsonDeserializationContext, used for default
     * deserialization.
     * @return A Java object representing the deserialized JSON element.
     * @throws JsonParseException If a parsing error occurs.
     */
    @Override
    public Object deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context) throws JsonParseException {
        // Check if the JSON element is a JsonPrimitive (not an object or array).
        if (json.isJsonPrimitive()) {
            JsonPrimitive primitive = json.getAsJsonPrimitive();

            // If the JsonPrimitive is a string, try to parse it as a date.
            if (primitive.isString()) {
                try {
                    // Parse the date string using the outputDateFormat.
                    Date date = outputDateFormat.parse(primitive.getAsString());
                    // Return the parsed date.
                    return date;
                } catch (ParseException e) {
                    // Ignore the exception and proceed to the next checks.
                }
            }

            // If the JsonPrimitive is a number, check if it can be treated as an integer.
            if (primitive.isNumber()) {
                double value = primitive.getAsDouble();
                // Check if the number is a whole number and within the range of an integer.
                if (value == Math.floor(value) && value <= Integer.MAX_VALUE && value >= Integer.MIN_VALUE) {
                    // Return the number as an Integer.
                    return primitive.getAsInt();
                }
            }
        }

        // If the JSON element is not a JsonPrimitive or not a valid date string or integer, deserialize it using the default deserializer.
        return context.deserialize(json, typeOfT);
    }

}
