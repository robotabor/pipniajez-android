package cz.centrumdeti.kiosekhce;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class ReaderLauncherActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ComponentName target = new ComponentName("cz.centrumdeti.kiosekhce", "cz.centrumdeti.kiosekhce.ReaderActivity");
        Intent intent = new Intent();
        intent.setComponent(target);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finishAndRemoveTask();
    }
}
