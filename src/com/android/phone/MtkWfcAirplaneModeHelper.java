/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.phone;

import android.os.AsyncResult;
import android.os.Handler;
import android.os.Looper;
import android.os.Message;
import android.util.Log;

import com.android.internal.telephony.Phone;

/** Orders the legacy MTK Wi-Fi flight-state notification before radio power changes. */
final class MtkWfcAirplaneModeHelper extends Handler {
    private static final String TAG = "MtkWfcAirplaneMode";
    private static final int EVENT_COMPLETE = 1;
    private static final int EVENT_TIMEOUT = 2;
    static final long TIMEOUT_MILLIS = 1000;

    private Object mPendingToken;
    private Runnable mChangeRadioPower;

    MtkWfcAirplaneModeHelper(Looper looper) {
        super(looper);
    }

    // All methods run on PhoneGlobals' looper.
    void prepare(Phone phone, boolean wifiEnabled, boolean airplaneMode, Runnable changeRadioPower) {
        cancel();
        Object token = new Object();
        mPendingToken = token;
        mChangeRadioPower = changeRadioPower;
        sendMessageDelayed(obtainMessage(EVENT_TIMEOUT, token), TIMEOUT_MILLIS);

        // WifiPdnHandler normally sends this through setWifiEnabled after RADIO_OFF.
        // With Wi-Fi retained across airplane mode, that is too late: EFUN has
        // already started IMS deregistration. Use the stock RIL's acknowledged
        // OEM command path to order the same EWIFIEN notification before EFUN.
        // wlan0 is the interface used by this legacy stock MTK stack.
        String command = "AT+EWIFIEN=\"wlan0\"," + (wifiEnabled ? 1 : 0)
                + "," + (airplaneMode ? 1 : 0);
        Log.i(TAG, "Preparing radio transition: airplaneMode=" + airplaneMode
                + ", wifiEnabled=" + wifiEnabled);
        try {
            phone.invokeOemRilRequestStrings(new String[] {command, ""},
                    obtainMessage(EVENT_COMPLETE, token));
        } catch (RuntimeException | LinkageError e) {
            Log.w(TAG, "Wi-Fi flight-state notification failed; continuing radio transition", e);
            finish(token);
        }
    }

    void cancel() {
        removeCallbacksAndMessages(null);
        mPendingToken = null;
        mChangeRadioPower = null;
    }

    @Override
    public void handleMessage(Message message) {
        if (message.what == EVENT_TIMEOUT) {
            if (message.obj == mPendingToken) {
                Log.w(TAG, "Wi-Fi flight-state notification timed out; continuing radio transition");
                finish(message.obj);
            }
        } else if (message.what == EVENT_COMPLETE && message.obj instanceof AsyncResult) {
            AsyncResult result = (AsyncResult) message.obj;
            if (result.userObj == mPendingToken) {
                if (result.exception != null) {
                    Log.w(TAG, "Modem rejected Wi-Fi flight-state notification", result.exception);
                } else {
                    Log.i(TAG, "Wi-Fi flight-state notification acknowledged");
                }
                finish(result.userObj);
            }
        }
    }

    private void finish(Object token) {
        if (token == null || token != mPendingToken) {
            return;
        }
        Runnable changeRadioPower = mChangeRadioPower;
        cancel();
        changeRadioPower.run();
    }
}
