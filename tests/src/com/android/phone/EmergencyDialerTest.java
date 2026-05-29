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

import static org.junit.Assert.assertEquals;

import android.media.ToneGenerator;
import android.view.KeyEvent;

import org.junit.Test;

public class EmergencyDialerTest {
    @Test
    public void normalizeDialerKeyCode_mapsNumpadDigits() {
        assertEquals(KeyEvent.KEYCODE_0,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_NUMPAD_0));
        assertEquals(KeyEvent.KEYCODE_5,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_NUMPAD_5));
        assertEquals(KeyEvent.KEYCODE_9,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_NUMPAD_9));
    }

    @Test
    public void normalizeDialerKeyCode_keepsDialerKeys() {
        assertEquals(KeyEvent.KEYCODE_1,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_1));
        assertEquals(KeyEvent.KEYCODE_STAR,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_STAR));
        assertEquals(KeyEvent.KEYCODE_POUND,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_POUND));
        assertEquals(KeyEvent.KEYCODE_DEL,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_DEL));
    }

    @Test
    public void normalizeDialerKeyCode_rejectsUnsupportedKeys() {
        assertEquals(KeyEvent.KEYCODE_UNKNOWN,
                EmergencyDialer.normalizeDialerKeyCode(KeyEvent.KEYCODE_A));
    }

    @Test
    public void normalizeDialerChar_mapsDigitsSymbolsAndKeypadLetters() {
        assertEquals(KeyEvent.KEYCODE_2, EmergencyDialer.normalizeDialerChar('2'));
        assertEquals(KeyEvent.KEYCODE_STAR, EmergencyDialer.normalizeDialerChar('*'));
        assertEquals(KeyEvent.KEYCODE_POUND, EmergencyDialer.normalizeDialerChar('#'));
        assertEquals(KeyEvent.KEYCODE_2, EmergencyDialer.normalizeDialerChar('A'));
        assertEquals(KeyEvent.KEYCODE_9, EmergencyDialer.normalizeDialerChar('z'));
    }

    @Test
    public void keyCodeToDtmfTone_mapsDialerDigits() {
        assertEquals(ToneGenerator.TONE_DTMF_3,
                EmergencyDialer.keyCodeToDtmfTone(KeyEvent.KEYCODE_3));
        assertEquals(ToneGenerator.TONE_DTMF_0,
                EmergencyDialer.keyCodeToDtmfTone(KeyEvent.KEYCODE_0));
        assertEquals(ToneGenerator.TONE_DTMF_S,
                EmergencyDialer.keyCodeToDtmfTone(KeyEvent.KEYCODE_STAR));
        assertEquals(ToneGenerator.TONE_DTMF_P,
                EmergencyDialer.keyCodeToDtmfTone(KeyEvent.KEYCODE_POUND));
    }
}
