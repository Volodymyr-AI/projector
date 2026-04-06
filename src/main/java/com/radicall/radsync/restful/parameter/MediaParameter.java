package com.radicall.radsync.restful.parameter;

import org.json.simple.JSONObject;

public class MediaParameter extends JSONObject {

    public MediaParameter() {
        this.put("meta", new JSONObject());
    }
    
    public void setS3Object(String s3Object) {
        this.put("s3_object", s3Object);
    }
    
    public Object getS3Object() {
        return this.get("s3_object");
    }
    /*
    public void setS3Objects(List s3Objects) {
        this.put("s3_objects", s3Objects);
    }
    
    public List getS3Objects() {
        return (List) this.get("s3_objects");
    }
    */
    public void setMeta(JSONObject meta) {
        this.put("meta", meta);
    }

    public JSONObject getMeta() {
        return (JSONObject) this.get("meta");
    }

    public void addMeta(String key, Object value) {
        JSONObject meta = this.getMeta();
        meta.put(key, value);
    }

    public Object getMeta(String key) {
        JSONObject meta = this.getMeta();
        return meta.get(key);
    }
}
