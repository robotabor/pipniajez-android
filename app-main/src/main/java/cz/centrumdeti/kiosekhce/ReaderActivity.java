package cz.centrumdeti.kiosekhce;

import android.media.MediaPlayer;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.tech.IsoDep;
import android.os.Bundle;
import android.os.SystemClock;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.WindowManager;

import androidx.annotation.Nullable;

import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;

import cz.centrumdeti.kiosekhce.databinding.ActivityReaderBinding;
import cz.spojenka.android.util.AsyncUtils;

public class ReaderActivity extends NfcActivityBase {

    private static final String TAG = ReaderActivity.class.getSimpleName();

    private ActivityReaderBinding ui;

    private String nfcAid;
    private long lastReadTime = 0;

    @Override
    protected void onCreateUI() {
        super.onCreateUI();
        ui = ActivityReaderBinding.inflate(getLayoutInflater());
        ui.etServerAddr.setText(UserData.getInstance(getApplication()).getServerAddr());
        ui.etServerAddr.addTextChangedListener(new TextWatcher() {
            @Override
            public void afterTextChanged(Editable s) {
                UserData.getInstance(getApplication()).setServerAddr(s.toString());
            }

            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {

            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {

            }
        });
    }

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        nfcAid = getString(R.string.nfc_aid);
        setContentView(ui.getRoot());
    }

    @Override
    protected void onNfcNotSupported() {

    }

    @Override
    protected void onNfcAdapterInitialized() {

    }

    @Override
    protected void onNfcAdapterEnabled() {

    }

    @Override
    protected void onNfcAdapterDisabled() {

    }

    @Override
    protected void onResumeNfc() {
        super.onResumeNfc();
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        adapter.enableReaderMode(
                this,
                this::handleTag,
                NfcAdapter.FLAG_READER_NFC_A | NfcAdapter.FLAG_READER_NFC_B | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK | NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS,
                null
        );
    }

    @Override
    protected void onPauseNfc() {
        super.onPauseNfc();
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        adapter.disableReaderMode(this);
    }

    private void handleTag(Tag tag) {
        Log.d(TAG, "Handling tag: " + tag);
        if (tag == null) {
            return;
        }

        long now = SystemClock.elapsedRealtime();
        if (now - lastReadTime < 1000) {
            Log.d(TAG, "Read timeout, ignoring tag");
            return;
        }

        AsyncUtils.supplyAsync(() -> {
            try (IsoDep isoDep = IsoDep.get(tag)) {
                isoDep.connect();

                byte[] selectResponse = isoDep.transceive(NfcCommon.selectApdu(nfcAid));
                if (!NfcCommon.checkStatusCode(selectResponse, NfcCommon.SW_OK)) {
                    Log.w(TAG, "Failed to select AID " + nfcAid + ", got response " + NfcCommon.encodeHex(selectResponse));
                    playSound(R.raw.tag_read_fail);
                    throw new UnsupportedOperationException();
                } else {
                    lastReadTime = SystemClock.elapsedRealtime();
                    playSound(R.raw.tag_read_ok);
                    return new String(selectResponse, 0, selectResponse.length - 2, StandardCharsets.UTF_8);
                }
            } catch (IOException e) {
                Log.e(TAG, "IO Error during tag communication", e);
                playSound(R.raw.tag_read_fail);
                throw e;
            }
        }).handleAsync((qrData, throwable) -> {
            if (throwable != null) {
                Log.e(TAG, "Error during scan", throwable);
            } else {
                Log.i(TAG, "Received data: " + qrData);
                try {
                    Log.i(TAG, "Sending QR data to server");
                    int status = postQrToServer(qrData);
                    if (status == 200) {
                        Log.i(TAG, "Sent.");
                        return qrData;
                    } else {
                        Log.e(TAG, "Server returned status code: " + status);
                        return null;
                    }
                } catch (IOException | URISyntaxException e) {
                    Log.e(TAG, "Error posting QR data to server", e);
                }
            }
            return null;
        }).whenCompleteAsync((result, throwable) -> {
            if (result != null) {
                ui.tvStatus.setText(result);
            } else {
                ui.tvStatus.setText(R.string.error);
            }
        }, AsyncUtils.getLifecycleExecutor(this));
    }

    private void playSound(int resId) {
        MediaPlayer player = MediaPlayer.create(this, resId);
        if (player != null) {
            player.setOnCompletionListener(mp -> {
                mp.reset();
                mp.release();
            });
            player.start();
        }
    }

    private int postQrToServer(String qrData) throws IOException, URISyntaxException {
        URL url = new URI("http://" + UserData.getInstance(getApplication()).getServerAddr() + "/api/barcode").toURL();
        Log.d(TAG, "POST to " + url + " data: " + qrData);
        HttpURLConnection conn = (HttpURLConnection) url.openConnection();
        conn.setRequestMethod("POST");
        conn.setRequestProperty("Content-Type", "text/plain");
        conn.setDoOutput(true);
        conn.getOutputStream().write(qrData.getBytes(StandardCharsets.UTF_8));
        return conn.getResponseCode();
    }
}
