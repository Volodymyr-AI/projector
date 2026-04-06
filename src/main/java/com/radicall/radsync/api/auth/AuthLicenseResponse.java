package com.radicall.radsync.api.auth;

import com.radicall.radsync.apiclient.APIResponse;
import java.util.Map;

/**
 *
 * @author Ihor
 */
public class AuthLicenseResponse {
    public final int code;
    public final String token_type;
    public final int expires_in;
    public final String access_token;
    public final String refresh_token;
    public final String error;
    public final String hint;
    public final String error_description;
    
    private final Map data;
    
    public AuthLicenseResponse(APIResponse response) {
        code = response.getCode();
        data = response.getData();
        token_type = getStringOrNull("token_type");
        access_token = getStringOrNull("access_token");
        refresh_token = getStringOrNull("refresh_token");
        error = getStringOrNull("error");
        hint = getStringOrNull("hint");
        error_description = getStringOrNull("error_description");
        
        var expiresObj = data.get("expires_in");
        expires_in = getInteger(expiresObj);
    }
    
    private String getStringOrNull(String key) {
        var value = data.get(key);
        if (value == null)
            return null;
        else
            return (String)value;
    }
    
    private int getInteger(Object value) {
        if (value == null)
            return -1;
        
        if (value instanceof Double val)
            return val.intValue();
        
        if (value instanceof Integer val)
            return val;
        
        if (value instanceof String val)
            try {
                return Integer.parseInt(val);
            } catch (NumberFormatException ex) {
                // No-op
            }
        
        return -1;
    }
}
