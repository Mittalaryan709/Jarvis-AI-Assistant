"""
listen.py - Vosk Hindi Speech Recognition
Device 9 (Intel WASAPI) - 48000Hz → 16000Hz resample
"""

import sys
import json
import queue
import numpy as np
import sounddevice as sd
from vosk import Model, KaldiRecognizer, SetLogLevel

# ─────────────────────────────────────────
MODEL_PATH   = "vosk-model-small-hi-0.22"
DEVICE_ID    = 9        # Intel WASAPI Microphone
DEVICE_RATE  = 48000    # Device ka native rate
VOSK_RATE    = 16000    # Vosk chahta hai 16000
BLOCK_SIZE   = 8000     # 48000 pe block
# ─────────────────────────────────────────

SetLogLevel(-1)

def resample(data, from_rate, to_rate):
    """Simple resample: 48000 → 16000 (factor 3)"""
    factor = from_rate // to_rate
    arr = np.frombuffer(data, dtype=np.int16)
    resampled = arr[::factor]  # har 3rd sample lo
    return resampled.astype(np.int16).tobytes()

def listen():
    try:
        model      = Model(MODEL_PATH)
        recognizer = KaldiRecognizer(model, VOSK_RATE)
        recognizer.SetWords(False)

        audio_queue = queue.Queue()

        def callback(indata, frames, time, status):
            audio_queue.put(bytes(indata))

        with sd.RawInputStream(
            samplerate=DEVICE_RATE,
            blocksize=BLOCK_SIZE,
            device=DEVICE_ID,
            dtype='int16',
            channels=1,
            callback=callback
        ):
            result_text   = ""
            silence_count = 0
            spoke         = False

            while True:
                data = audio_queue.get()
                data = resample(data, DEVICE_RATE, VOSK_RATE)

                if recognizer.AcceptWaveform(data):
                    result = json.loads(recognizer.Result())
                    text   = result.get("text", "").strip()
                    if text:
                        result_text = text
                        break
                else:
                    partial = json.loads(recognizer.PartialResult())
                    p_text  = partial.get("partial", "").strip()

                    if p_text:
                        spoke = True
                        silence_count = 0
                    else:
                        if spoke:
                            silence_count += 1

                    if spoke and silence_count > 8:
                        final = json.loads(recognizer.FinalResult())
                        result_text = final.get("text", "").strip()
                        break

                    if not spoke and silence_count > 80:
                        break

        print(result_text, flush=True)

    except Exception as e:
        sys.stderr.write("ERROR: " + str(e) + "\n")
        print("", flush=True)

if __name__ == "__main__":
    listen()