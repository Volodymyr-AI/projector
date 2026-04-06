package com.radicall.radsync.apiclient;

import java.util.Collections;
import java.util.Map;

/**
 *
 * @author Mark
 */
public class APIResponse {

    private int code;
    private Map<String, Object> data;

    public APIResponse(int code, Map<String, Object> data) {
        this.code = code;
        this.data = data;
    }

    public void setCode(int code) {
        this.code = code;
    }
    
    public int getCode() {
        return code;
    }

    public Map<String, Object> getData() {
        return Collections.unmodifiableMap(data);
    }
}
