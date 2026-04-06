/*
 * To change this license header, choose License Headers in Project Properties.
 * To change this template file, choose Tools | Templates
 * and open the template in the editor.
 */
package com.radicall.radsync.restful.response.login.success;

/**
 *
 * @author Mark
 */
public class LoginSuccessResponseData {

    public String token;
    public Boolean verify;
    public Boolean mfa_verified;

    public LoginSuccessResponseData() {
        // Do something
    }

    public void setToken(String token) {
        this.token = token;
    }

    public void setVerify(Boolean verify) {
        this.verify = verify;
    }

    public void setMfaVerified(Boolean mfa_verified) {
        this.mfa_verified = mfa_verified;
    }

    public String getToken() {
        return this.token;
    }

    public Boolean getVerify() {
        return this.verify;
    }

    public Boolean getMfaVerified() {
        return this.mfa_verified;
    }
}
