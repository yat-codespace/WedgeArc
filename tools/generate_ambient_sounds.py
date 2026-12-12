#!/usr/bin/env python3
"""
Generates three warm, organic, seamless 15-second loopable ambient audio WAV files
in app/src/main/res/raw/:
  - sound_brown_noise.wav : Multi-stage low-pass filtered deep brown noise
  - sound_rain.wav        : Filtered pink-noise rainfall + gentle water droplets + warmth
  - sound_warm_hum.wav    : Lush, slow-breathing lo-fi ambient chord pad

Uses only Python standard library modules (math, os, random, struct, wave).
"""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
DURATION_SECONDS = 15
NUM_SAMPLES = SAMPLE_RATE * DURATION_SECONDS
FADE_SECONDS = 2
FADE_SAMPLES = SAMPLE_RATE * FADE_SECONDS
MAX_INT16 = 32767

SCRIPT_DIR = os.path.dirname(os.path.abspath(__file__))
PROJECT_ROOT = os.path.dirname(SCRIPT_DIR)
RAW_DIR = os.path.join(PROJECT_ROOT, "app", "src", "main", "res", "raw")


def one_pole_alpha(cutoff_hz: float) -> float:
    return 1.0 - math.exp(-2.0 * math.pi * cutoff_hz / SAMPLE_RATE)


def dc_block(samples: list[float], cutoff_hz: float = 16.0) -> list[float]:
    r = 1.0 - (2.0 * math.pi * cutoff_hz / SAMPLE_RATE)
    out = [0.0] * len(samples)
    x_prev = 0.0
    y_prev = 0.0
    for i, x in enumerate(samples):
        y = x - x_prev + r * y_prev
        x_prev = x
        y_prev = y
        out[i] = y
    return out


def equal_power_loop_crossfade(samples: list[float], target_length: int, fade_len: int) -> list[float]:
    """
    Crossfades the tail [target_length : target_length + fade_len] into the head [0 : fade_len]
    using equal-power sin/cos curves so the end of the clip flows seamlessly into sample 0.
    """
    output = list(samples[:target_length])
    for i in range(fade_len):
        t = i / fade_len
        head_gain = math.sin(0.5 * math.pi * t)
        tail_gain = math.cos(0.5 * math.pi * t)
        output[i] = samples[i] * head_gain + samples[target_length + i] * tail_gain
    return output


def soft_limit_and_normalize(samples: list[float], target_peak: float = 0.48) -> list[float]:
    # Gentle soft-knee tanh compression to tame any rare transient spikes organically
    shaped = [math.tanh(s * 1.15) for s in samples]
    peak = max((abs(s) for s in shaped), default=0.0)
    if peak <= 1e-9:
        return shaped
    scale = target_peak / peak
    return [s * scale for s in shaped]


def write_mono_wav(filepath: str, samples: list[float]) -> None:
    os.makedirs(os.path.dirname(filepath), exist_ok=True)
    pcm_bytes = bytearray(len(samples) * 2)
    for idx, sample in enumerate(samples):
        clamped = max(-1.0, min(1.0, sample))
        int_val = int(round(clamped * MAX_INT16))
        struct.pack_into("<h", pcm_bytes, idx * 2, int_val)

    with wave.open(filepath, "wb") as wav_file:
        wav_file.setnchannels(1)
        wav_file.setsampwidth(2)
        wav_file.setframerate(SAMPLE_RATE)
        wav_file.writeframes(pcm_bytes)


def generate_brown_noise(rng: random.Random) -> list[float]:
    """
    Multi-stage low-pass filtered deep brown noise with zero harsh high-frequency hiss,
    evoking a warm distant waterfall or cozy cabin rumble.
    """
    total_len = NUM_SAMPLES + FADE_SAMPLES
    raw = [0.0] * total_len

    a_int = one_pole_alpha(28.0)
    a_lp1 = one_pole_alpha(380.0)
    a_lp2 = one_pole_alpha(260.0)
    a_lp3 = one_pole_alpha(190.0)

    brown = 0.0
    lp1 = 0.0
    lp2 = 0.0
    lp3 = 0.0

    # Settle filter states prior to recording
    for _ in range(SAMPLE_RATE // 2):
        white = (rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0)) / 3.0
        brown += a_int * (white - brown)
        lp1 += a_lp1 * (brown - lp1)
        lp2 += a_lp2 * (lp1 - lp2)
        lp3 += a_lp3 * (lp2 - lp3)

    for i in range(total_len):
        t = i / SAMPLE_RATE
        white = (rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0)) / 3.0
        brown += a_int * (white - brown)
        lp1 += a_lp1 * (brown - lp1)
        lp2 += a_lp2 * (lp1 - lp2)
        lp3 += a_lp3 * (lp2 - lp3)

        # Very subtle slow airflow/waterfall modulation
        swell = 0.93 + 0.07 * math.sin(2.0 * math.pi * (1.0 / 15.0) * t)
        raw[i] = lp3 * swell

    cleaned = dc_block(raw, cutoff_hz=18.0)
    looped = equal_power_loop_crossfade(cleaned, NUM_SAMPLES, FADE_SAMPLES)
    return soft_limit_and_normalize(looped, target_peak=0.46)


def generate_rain(rng: random.Random) -> list[float]:
    """
    Soft filtered pink-noise rainfall layered with gentle randomized water droplet taps
    and subtle low-end ambient warmth.
    """
    total_len = NUM_SAMPLES + FADE_SAMPLES
    bed = [0.0] * total_len

    # Paul Kellet pink noise state variables
    b0 = b1 = b2 = b3 = b4 = b5 = b6 = 0.0

    a_rain_lp1 = one_pole_alpha(2100.0)
    a_rain_lp2 = one_pole_alpha(1350.0)
    a_warm_lp1 = one_pole_alpha(240.0)
    a_warm_lp2 = one_pole_alpha(160.0)

    rain_lp1 = 0.0
    rain_lp2 = 0.0
    warm_lp1 = 0.0
    warm_lp2 = 0.0

    # Settle filters
    for _ in range(SAMPLE_RATE // 3):
        w = rng.uniform(-1.0, 1.0)
        b0 = 0.99886 * b0 + w * 0.0555179
        b1 = 0.99332 * b1 + w * 0.0750759
        b2 = 0.96900 * b2 + w * 0.1538520
        b3 = 0.86650 * b3 + w * 0.3104856
        b4 = 0.55000 * b4 + w * 0.5329522
        b5 = -0.7616 * b5 - w * 0.0168980
        pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
        b6 = w * 0.115926
        rain_lp1 += a_rain_lp1 * (pink - rain_lp1)
        rain_lp2 += a_rain_lp2 * (rain_lp1 - rain_lp2)
        warm_lp1 += a_warm_lp1 * (pink - warm_lp1)
        warm_lp2 += a_warm_lp2 * (warm_lp1 - warm_lp2)

    for i in range(total_len):
        t = i / SAMPLE_RATE
        w = (rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0)) * 0.5
        b0 = 0.99886 * b0 + w * 0.0555179
        b1 = 0.99332 * b1 + w * 0.0750759
        b2 = 0.96900 * b2 + w * 0.1538520
        b3 = 0.86650 * b3 + w * 0.3104856
        b4 = 0.55000 * b4 + w * 0.5329522
        b5 = -0.7616 * b5 - w * 0.0168980
        pink = b0 + b1 + b2 + b3 + b4 + b5 + b6 + w * 0.5362
        b6 = w * 0.115926

        rain_lp1 += a_rain_lp1 * (pink - rain_lp1)
        rain_lp2 += a_rain_lp2 * (rain_lp1 - rain_lp2)

        warm_lp1 += a_warm_lp1 * (pink - warm_lp1)
        warm_lp2 += a_warm_lp2 * (warm_lp1 - warm_lp2)

        swell = 0.91 + 0.09 * math.sin(2.0 * math.pi * (2.0 / 15.0) * t)
        bed[i] = (rain_lp2 * 0.22 + warm_lp2 * 0.14) * swell

    # Layer gentle randomized water droplet taps with natural bubble-chirp envelope
    droplet_layer = [0.0] * total_len
    num_droplets = 75
    droplet_len = int(0.095 * SAMPLE_RATE)
    for _ in range(num_droplets):
        start_idx = rng.randint(0, total_len - droplet_len - 1)
        base_freq = rng.uniform(440.0, 1180.0)
        amp = rng.uniform(0.05, 0.14)
        decay_rate = rng.uniform(32.0, 58.0)
        chirp_amount = rng.uniform(0.10, 0.24)
        phase = 0.0
        for j in range(droplet_len):
            dt = j / SAMPLE_RATE
            attack = 1.0 - math.exp(-dt * 950.0)
            env = attack * math.exp(-dt * decay_rate)
            inst_freq = base_freq * (1.0 + chirp_amount * (1.0 - math.exp(-dt * 85.0)))
            phase += 2.0 * math.pi * inst_freq / SAMPLE_RATE
            droplet_layer[start_idx + j] += amp * env * math.sin(phase)

    # Soften droplet transients slightly with a gentle low-pass
    a_drop_lp = one_pole_alpha(2400.0)
    drop_lp = 0.0
    combined = [0.0] * total_len
    for i in range(total_len):
        drop_lp += a_drop_lp * (droplet_layer[i] - drop_lp)
        combined[i] = bed[i] + drop_lp

    cleaned = dc_block(combined, cutoff_hz=20.0)
    looped = equal_power_loop_crossfade(cleaned, NUM_SAMPLES, FADE_SAMPLES)
    return soft_limit_and_normalize(looped, target_peak=0.45)


def generate_warm_hum(rng: random.Random) -> list[float]:
    """
    Lush, slow-breathing ambient lo-fi chord pad (Cmaj9 voicing) using detuned warm
    harmonics, dynamic low-pass filtering, subtle tape warmth, and slow voice swells.
    """
    total_len = NUM_SAMPLES + FADE_SAMPLES

    # Cmaj9 voicing (Hz): C2 (sub), C3, G3, B3, D4, E4
    voices = [
        # (freq_hz, base_amp, swell_hz, swell_phase)
        (65.41, 0.24, 1.0 / 15.0, 0.0),
        (130.81, 0.34, 2.0 / 15.0, 0.7),
        (196.00, 0.26, 1.0 / 10.0, 1.8),
        (246.94, 0.16, 1.0 / 7.5, 2.9),
        (293.66, 0.15, 1.0 / 12.0, 4.1),
        (329.63, 0.14, 1.0 / 9.0, 5.2),
    ]
    detune_cents = (-6.5, 0.0, 6.5)

    # Precompute phase steps and random initial phases for analog chorus richness
    oscillators = []
    for freq, amp, swell_hz, swell_phase in voices:
        voice_oscs = []
        for cents in detune_cents:
            detuned_freq = freq * (2.0 ** (cents / 1200.0))
            init_phase = rng.uniform(0.0, 2.0 * math.pi)
            voice_oscs.append((detuned_freq, init_phase))
        oscillators.append((amp, swell_hz, swell_phase, voice_oscs))

    # Subtle warm tape noise floor
    a_tape_int = one_pole_alpha(30.0)
    a_tape_lp = one_pole_alpha(220.0)
    tape_brown = 0.0
    tape_lp = 0.0

    # Two cascaded dynamic low-pass stages for the chord pad
    lp1 = 0.0
    lp2 = 0.0

    raw = [0.0] * total_len
    for i in range(total_len):
        t = i / SAMPLE_RATE

        pad_sample = 0.0
        for amp, swell_hz, swell_phase, voice_oscs in oscillators:
            # Slow organic voice breathing between 0.55 and 1.0
            voice_swell = 0.775 + 0.225 * math.sin(2.0 * math.pi * swell_hz * t + swell_phase)
            detune_sum = 0.0
            for detuned_freq, init_phase in voice_oscs:
                p = 2.0 * math.pi * detuned_freq * t + init_phase
                # Warm analog harmonic stack (fundamental + gentle 2nd & 3rd partials)
                detune_sum += (
                    math.sin(p)
                    + 0.26 * math.sin(2.0 * p)
                    + 0.09 * math.sin(3.0 * p)
                )
            pad_sample += (amp / len(detune_cents)) * voice_swell * detune_sum

        # Master slow filter & amplitude swell (breathes across the 15s loop)
        filter_lfo = 0.5 + 0.5 * math.sin(2.0 * math.pi * (1.0 / 15.0) * t - 0.5 * math.pi)
        cutoff_hz = 310.0 + 260.0 * filter_lfo
        a_pad_lp = one_pole_alpha(cutoff_hz)
        lp1 += a_pad_lp * (pad_sample - lp1)
        lp2 += a_pad_lp * (lp1 - lp2)

        master_swell = 0.84 + 0.16 * math.sin(2.0 * math.pi * (2.0 / 15.0) * t + 0.4)

        # Tiny lo-fi tape warmth
        w = rng.uniform(-1.0, 1.0)
        tape_brown += a_tape_int * (w - tape_brown)
        tape_lp += a_tape_lp * (tape_brown - tape_lp)

        raw[i] = lp2 * master_swell + tape_lp * 0.025

    cleaned = dc_block(raw, cutoff_hz=18.0)
    looped = equal_power_loop_crossfade(cleaned, NUM_SAMPLES, FADE_SAMPLES)
    return soft_limit_and_normalize(looped, target_peak=0.44)


def main() -> None:
    rng = random.Random(2026)

    generators = [
        ("sound_brown_noise.wav", generate_brown_noise),
        ("sound_rain.wav", generate_rain),
        ("sound_warm_hum.wav", generate_warm_hum),
    ]

    for filename, generator in generators:
        filepath = os.path.join(RAW_DIR, filename)
        samples = generator(rng)
        write_mono_wav(filepath, samples)
        size_kb = os.path.getsize(filepath) / 1024.0
        print(f"Generated {filepath} ({len(samples)} samples, {DURATION_SECONDS}s, {size_kb:.1f} KB)")


if __name__ == "__main__":
    main()
