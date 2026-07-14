package cz.centrumdeti.kiosekhce;

import android.app.PendingIntent;
import android.content.ComponentName;
import android.content.Intent;
import android.nfc.cardemulation.CardEmulation;
import android.nfc.tech.IsoDep;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;

import androidx.activity.result.ActivityResultLauncher;
import androidx.annotation.Nullable;

import com.google.zxing.BarcodeFormat;

import cz.centrumdeti.kiosekhce.databinding.ActivityHceBinding;
import cz.spojenka.android.util.ViewUtils;

public class HceActivity extends NfcActivityBase {

    private ActivityHceBinding ui;
    private boolean showingAnimatedIcon;

    private CardEmulation cardEmulation;

    private ActivityResultLauncher<BarcodeFormat> qrScanLauncher;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(ui.getRoot());

        qrScanLauncher = registerForActivityResult(ZxingScanActivity.SCAN_STRING, result -> {
            if (result != null) {
                UserData.getInstance(getApplication()).setUserLink(result);
                if (adapter != null && adapter.isEnabled()) {
                    setHceOnStatusInfo();
                }
            }
        });

        ui.btnEnableNfc.setOnClickListener(v -> callNfcSettings());
    }

    @Override
    protected void onCreateUI() {
        super.onCreateUI();
        ui = ActivityHceBinding.inflate(getLayoutInflater());
    }

    @Override
    protected void onNfcAdapterInitialized() {
        cardEmulation = CardEmulation.getInstance(adapter);
        if (adapter.isEnabled()) {
            setHceOnStatusInfo();
        } else {
            setNfcOffStatusInfo();
        }
    }

    private void setNfcOffStatusInfo() {
        ui.ivStatusImage.setImageResource(R.drawable.ic_contactless_off_48px);
        showingAnimatedIcon = false;
        ui.tvStatusText.setText(R.string.nfc_enable_prompt);
        ui.btnEnableNfc.setVisibility(View.VISIBLE);
    }

    private void setHceOnStatusInfo() {
        ui.btnEnableNfc.setVisibility(View.GONE);
        if (UserData.getInstance(getApplication()).getUserLink() == null) {
            ui.btnChangeQR.setText(R.string.btn_change_qr_initial);
            ui.ivStatusImage.setVisibility(View.GONE);
            ui.tvStatusText.setText(R.string.init_qr_text);
        } else {
            if (!showingAnimatedIcon) {
                ViewUtils.setAnimatedDrawableAndStart(ui.ivStatusImage, R.drawable.ic_contactless_animated);
                showingAnimatedIcon = true;
            }
            ui.ivStatusImage.setVisibility(View.VISIBLE);
            ui.tvStatusText.setText(R.string.nfc_sharing);
            ui.btnChangeQR.setText(R.string.btn_change_qr);
        }
        ui.btnChangeQR.setOnClickListener(v -> callQrImport());
    }

    @Override
    protected void onNfcNotSupported() {
        ui.ivStatusImage.setImageResource(R.drawable.ic_contactless_off_48px);
        showingAnimatedIcon = false;
        ui.tvStatusText.setText(R.string.nfc_not_supported);
    }

    @Override
    protected void onNfcAdapterEnabled() {
        setHceOnStatusInfo();
    }

    @Override
    protected void onNfcAdapterDisabled() {
        setNfcOffStatusInfo();
    }

    @Override
    protected void onResumeNfc() {
        super.onResumeNfc();
        cardEmulation.setPreferredService(this, new ComponentName(this, KiosekHceService.class));
        //add foreground dispatch to suppress system NFC tag discovery processes when HCEing
        adapter.enableForegroundDispatch(
                this,
                PendingIntent.getActivity(
                        this,
                        0,
                        new Intent(this, getClass())
                                .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_MUTABLE
                ),
                null,
                new String[][]{new String[]{IsoDep.class.getName()}}
        );
    }

    @Override
    protected void onPauseNfc() {
        super.onPauseNfc();
        cardEmulation.unsetPreferredService(this);
        adapter.disableForegroundDispatch(this);
    }

    private void callQrImport() {
        qrScanLauncher.launch(BarcodeFormat.QR_CODE);
    }
}
