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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import android.os.AsyncResult;
import android.os.Message;
import android.testing.AndroidTestingRunner;
import android.testing.TestableLooper;

import com.android.TelephonyTestBase;
import com.android.internal.telephony.Phone;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;

@RunWith(AndroidTestingRunner.class)
@TestableLooper.RunWithLooper
public class MtkWfcAirplaneModeHelperTest extends TelephonyTestBase {
    @Mock private Phone mPhone;
    @Mock private Runnable mRadioOff;
    @Mock private Runnable mRadioOn;

    private TestableLooper mLooper;
    private MtkWfcAirplaneModeHelper mHelper;

    @Before
    public void setUp() throws Exception {
        super.setUp();
        mLooper = TestableLooper.get(this);
        mHelper = new MtkWfcAirplaneModeHelper(mLooper.getLooper());
    }

    @After
    public void tearDown() throws Exception {
        mHelper.cancel();
        super.tearDown();
    }

    @Test
    public void radioPowerWaitsForAcknowledgement() {
        Message reply = enterAirplaneMode();
        mLooper.processAllMessages();
        verify(mRadioOff, never()).run();

        reply(reply, null);
        verify(mRadioOff).run();
        expireTimeout();
        verify(mRadioOff, times(1)).run();
    }

    @Test
    public void modemErrorStillChangesRadioPower() {
        reply(enterAirplaneMode(), new IllegalStateException("Modem rejected command"));
        verify(mRadioOff).run();
    }

    @Test
    public void synchronousFailureStillChangesRadioPower() {
        doThrow(new IllegalStateException("RIL unavailable")).when(mPhone)
                .invokeOemRilRequestStrings(any(String[].class), any(Message.class));
        mHelper.prepare(mPhone, true, true, mRadioOff);
        verify(mRadioOff).run();
        expireTimeout();
        verify(mRadioOff, times(1)).run();
    }

    @Test
    public void timeoutChangesRadioPowerAndIgnoresLateReply() {
        Message reply = enterAirplaneMode();
        expireTimeout();
        verify(mRadioOff).run();
        reply(reply, null);
        verify(mRadioOff, times(1)).run();
    }

    @Test
    public void rapidReversalIgnoresPreviousReply() {
        Message entryReply = enterAirplaneMode();
        mHelper.prepare(mPhone, true, false, mRadioOn);
        Message exitReply = captureReply("AT+EWIFIEN=\"wlan0\",1,0");

        reply(entryReply, null);
        verify(mRadioOff, never()).run();
        verify(mRadioOn, never()).run();
        reply(exitReply, null);
        verify(mRadioOn).run();
        expireTimeout();
        verify(mRadioOff, never()).run();
        verify(mRadioOn, times(1)).run();
    }

    @Test
    public void cancelIgnoresReplyAndTimeout() {
        Message reply = enterAirplaneMode();
        mHelper.cancel();
        reply(reply, null);
        expireTimeout();
        verify(mRadioOff, never()).run();
    }

    @Test
    public void leavingAirplaneModeReportsWifiDisabledIfItWasTurnedOff() {
        mHelper.prepare(mPhone, false, false, mRadioOn);
        reply(captureReply("AT+EWIFIEN=\"wlan0\",0,0"), null);
        verify(mRadioOn).run();
    }

    private Message enterAirplaneMode() {
        mHelper.prepare(mPhone, true, true, mRadioOff);
        return captureReply("AT+EWIFIEN=\"wlan0\",1,1");
    }

    private Message captureReply(String command) {
        ArgumentCaptor<Message> reply = ArgumentCaptor.forClass(Message.class);
        verify(mPhone).invokeOemRilRequestStrings(eq(new String[] {command, ""}), reply.capture());
        return reply.getValue();
    }

    private void reply(Message reply, Throwable error) {
        AsyncResult.forMessage(reply, null, error);
        reply.sendToTarget();
        mLooper.processAllMessages();
    }

    private void expireTimeout() {
        mLooper.moveTimeForward(MtkWfcAirplaneModeHelper.TIMEOUT_MILLIS + 1);
        mLooper.processAllMessages();
    }
}
