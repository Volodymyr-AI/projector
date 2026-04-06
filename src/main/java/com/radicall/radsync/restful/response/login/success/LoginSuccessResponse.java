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
public class LoginSuccessResponse {

    public Boolean error;
    public LoginSuccessResponseData data;
    public int notification;

    LoginSuccessResponse() {
        // Do Something
    }

    public void setError(Boolean error) {
        this.error = error;
    }

    public void setData(LoginSuccessResponseData data) {
        this.data = data;
    }

    public void setNotification(int notification) {
        this.notification = notification;
    }

    public Boolean getError() {
        return this.error;
    }

    public LoginSuccessResponseData getData() {
        return this.data;
    }

    public int getNotification() {
        return this.notification;
    }
}
