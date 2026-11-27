

package com.darktile.openhubx;

import androidx.annotation.Nullable;

import com.darktile.dataautoaccess.annotation.AutoAccess;
import com.darktile.openhubx.dao.AuthUser;
import com.darktile.openhubx.mvp.model.User;

import java.util.Locale;

/**
 * Created on 2017/7/14.
 *
 * @author ThirtyDegreesRay
 */

public enum  AppData {
    INSTANCE;

    @AutoAccess(dataName = "appData_loggedUser") User loggedUser;
    @AutoAccess(dataName = "appData_authUser") AuthUser authUser;
    @AutoAccess(dataName = "appData_systemDefaultLocal") Locale systemDefaultLocal;

    public User getLoggedUser() {
        return loggedUser;
    }

    /** Signed-in login, or null in guest browse. */
    public String getLoggedLogin() {
        return loggedUser == null ? null : loggedUser.getLogin();
    }

    public void setLoggedUser(User loggedUser) {
        this.loggedUser = loggedUser;
    }

    public AuthUser getAuthUser() {
        return authUser;
    }

    public void setAuthUser(AuthUser authUser) {
        this.authUser = authUser;
    }

    @Nullable public String getAccessToken() {
        return authUser == null ? null : authUser.getAccessToken();
    }

    public Locale getSystemDefaultLocal() {
        if(systemDefaultLocal == null){
            systemDefaultLocal = Locale.getDefault();
        }
        return systemDefaultLocal;
    }

}
