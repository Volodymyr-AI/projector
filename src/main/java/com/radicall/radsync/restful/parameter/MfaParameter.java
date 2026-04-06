/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.radicall.radsync.restful.parameter;

/**
 *
 * @author Mark
 */
public class MfaParameter {

    public String code;

    public MfaParameter(String code) {
        this.code = code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getCode() {
        return this.code;
    }
}
