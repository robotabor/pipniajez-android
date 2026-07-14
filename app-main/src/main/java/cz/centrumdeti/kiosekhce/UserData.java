package cz.centrumdeti.kiosekhce;

import android.app.Application;
import android.content.SharedPreferences;

public class UserData {

    private final SharedPreferences prefs;

    private UserData(Application app) {
        prefs = app.getSharedPreferences("user_data", Application.MODE_PRIVATE);
    }

    public static UserData getInstance(Application app) {
        return new UserData(app);
    }

    public void setUserLink(String link) {
        prefs.edit().putString("user_link", link).apply();
    }

    public String getUserLink() {
        return prefs.getString("user_link", null);
    }

    public String getServerAddr() {
        return prefs.getString("server_addr", "jidlo.centrumdeti.cz:5173");
    }

    public void setServerAddr(String addr) {
        prefs.edit().putString("server_addr", addr).apply();
    }
}
