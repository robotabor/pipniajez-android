package cz.centrumdeti.kiosekhce;

import android.nfc.cardemulation.HostApduService;
import android.os.Bundle;
import android.util.Log;

import java.nio.charset.StandardCharsets;

public class KiosekHceService extends HostApduService {

    private static final String TAG = KiosekHceService.class.getSimpleName();

    @Override
    public byte[] processCommandApdu(byte[] commandApdu, Bundle extras) {
        String userLink = UserData.getInstance(getApplication()).getUserLink();
        if (NfcCommon.checkCommand(commandApdu, NfcCommon.CMD_SELECT_APDU)) {
            Log.d(TAG, "SELECT command received");
            if (userLink != null) {
                byte[] userLinkBytes = userLink.getBytes(StandardCharsets.UTF_8);
                byte[] result = new byte[userLinkBytes.length + 2];
                System.arraycopy(userLinkBytes, 0, result, 0, userLinkBytes.length);
                System.arraycopy(NfcCommon.SW_OK, 0, result, userLinkBytes.length, NfcCommon.SW_OK.length);
                return result;
            } else {
                return NfcCommon.SW_OK;
            }
        } else {
            Log.e(TAG, "Unsupported command: " + NfcCommon.encodeHex(commandApdu));
            return NfcCommon.SW_COMMAND_NOT_ALLOWED;
        }
    }

    @Override
    public void onDeactivated(int reason) {

    }
}
