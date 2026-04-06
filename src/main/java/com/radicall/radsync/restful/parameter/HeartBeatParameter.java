package com.radicall.radsync.restful.parameter;

import com.radicall.radsync.util.AppProperty;

public class HeartBeatParameter {

    public String artifactId;
    public String version;

    public HeartBeatParameter() {
        this.artifactId = AppProperty.artifactId;
        this.version = AppProperty.version;
    }

    public String getArtifactId() {
        return this.artifactId;
    }

    public String getVersion() {
        return this.version;
    }
}
