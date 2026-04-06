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
public class LoginParameter {

    public String username;
    public String password;

    /**
     * Instantiate LoginParameter
     *
     * @param username the Username
     * @param password the Password
     */
    public LoginParameter(String username, String password) {
        this.username = username;
        this.password = password;
    }

    /**
     * Set the LoginParameter Username
     *
     * @param username the Username
     */
    public void setUsername(String username) {
        this.username = username;
    }

    /**
     * Set the LoginParameter Password
     *
     * @param password the Password
     */
    public void setPassword(String password) {
        this.password = password;
    }

    /**
     * Get the LoginParameter Username
     *
     * @return String the Username
     */
    public String getUsername() {
        return this.username;
    }

    /**
     * Get the LoginParameter Password
     *
     * @return String the Password
     */
    public String getPassword() {
        return this.password;
    }
}
