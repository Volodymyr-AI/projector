package com.radicall.radsync.api.auth;

import com.radicall.radsync.GlobalVariables;
import com.radicall.radsync.configuration.Configuration;
import com.radicall.radsync.util.DecodedToken;
import com.radicall.radsync.util.enums.ConfigurationProperty;
import java.io.UnsupportedEncodingException;

@Deprecated
public class AuthLoginUser {
    private static final Configuration config = GlobalVariables.getConfig();
    public static String token;
    public static int userId;
    public static int officeId;
    public static String username;

    public AuthLoginUser() {
        loadFromDatabase();
    }

    private void loadFromDatabase() {
        AuthLoginUser.token = config.getString(ConfigurationProperty.token);
        AuthLoginUser.userId = config.getInt(ConfigurationProperty.userID);
        AuthLoginUser.officeId = config.getInt(ConfigurationProperty.officeID);
        AuthLoginUser.username = config.getString(ConfigurationProperty.username);
    }

    public static void decodeToken(String token) throws UnsupportedEncodingException {
        DecodedToken decodedToken = DecodedToken.getDecoded(token);
        AuthLoginUser.setUserId(Integer.parseInt(decodedToken.sub));
        AuthLoginUser.setOfficeId(decodedToken.office_id);
        
    }

    public static void setToken(String token) {
        AuthLoginUser.token = token;
        config.update(ConfigurationProperty.token, token);
    }

    public static void setUserId(int userId) {
        AuthLoginUser.userId = userId;
        config.update(ConfigurationProperty.userID, userId);
    }

    public static void setOfficeId(int officeId) {
        AuthLoginUser.officeId = officeId;
        config.update(ConfigurationProperty.officeID, officeId);
    }

    public static void setUserName(String username) {
        AuthLoginUser.username = username;
        config.update(ConfigurationProperty.username, username);
    }
}
