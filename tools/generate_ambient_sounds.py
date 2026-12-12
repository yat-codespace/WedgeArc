#!/usr/bin/env python3
"""
Synthesizes three unmistakably distinct, pleasant 16-second seamless loops at 44100 Hz
in app/src/main/res/raw/ using only Python standard libraries (math, os, random, struct, wave):
  1. sound_brown_noise.wav : Ocean Swell (low-pass rumble + overlapping 8s wave swells)
  2. sound_rain.wav        : Pentatonic Chimes & Drizzle (soft high-passed drizzle + chimes)
  3. sound_warm_hum.wav    : Lo-Fi Ambient Chord Pad (Fmaj7 -> Em7 -> Dm7 -> Cmaj7 progression)
"""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 44100
DURATION_SECONDS = 16
NUM_SAMPLES = SAMPLE_RATE * DURATION_SECONDS
FADE_SECONDS = 2
FADE_SAMPLES = SAMPLE_RATE * FADE_SECONDS
MAX_INT16 = 32767
TARGET_PEAK = 0.75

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
    Crossfades [target_length : target_length + fade_len] into [0 : fade_len]
    with equal-power sin/cos curves so sample target_length - 1 flows cleanly into sample 0.
    """
    output = list(samples[:target_length])
    for i in range(fade_len):
        t = i / fade_len
        head_gain = math.sin(0.5 * math.pi * t)
        tail_gain = math.cos(0.5 * math.pi * t)
        output[i] = samples[i] * head_gain + samples[target_length + i] * tail_gain
    return output


def normalize_peak(samples: list[float], target_peak: float = TARGET_PEAK) -> list[float]:
    peak = max((abs(s) for s in samples), default=0.0)
    if peak <= 1e-9:
        return samples
    scale = target_peak / peak
    return [s * scale for s in samples]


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


def generate_ocean_swell(rng: random.Random) -> list[float]:
    """
    1. sound_brown_noise.wav (Ocean Swell):
    Heavily low-pass filtered deep rumble modulated by slow, overlapping 8-second
    sinusoidal ocean wave swells so it rises and falls gently like distant surf.
    """
    total_len = NUM_SAMPLES + FADE_SAMPLES
    raw = [0.0] * total_len

    # Deep brown rumble + softer surf wash layer
    a_brown = one_pole_alpha(26.0)
    a_rumble_lp1 = one_pole_alpha(320.0)
    a_rumble_lp2 = one_pole_alpha(190.0)

    a_surf_lp1 = one_pole_alpha(720.0)
    a_surf_lp2 = one_pole_alpha(460.0)

    brown = 0.0
    rumble1 = rumble2 = 0.0
    surf1 = surf2 = 0.0

    # Settle filters before capture
    for _ in range(SAMPLE_RATE // 2):
        white = (rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0)) / 3.0
        brown += a_brown * (white - brown)
        rumble1 += a_rumble_lp1 * (brown - rumble1)
        rumble2 += a_rumble_lp2 * (rumble1 - rumble2)
        surf1 += a_surf_lp1 * (brown - surf1)
        surf2 += a_surf_lp2 * (surf1 - surf2)

    for i in range(total_len):
        t = i / SAMPLE_RATE
        white = (rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0) + rng.uniform(-1.0, 1.0)) / 3.0
        brown += a_brown * (white - brown)
        rumble1 += a_rumble_lp1 * (brown - rumble1)
        rumble2 += a_rumble_lp2 * (rumble1 - rumble2)

        surf1 += a_surf_lp1 * (brown - surf1)
        surf2 += a_surf_lp2 * (surf1 - surf2)

        # Two overlapping 8-second ocean swells (exact 2 cycles in 16s)
        wave_a = 0.5 + 0.5 * math.sin(2.0 * math.pi * (t / 8.0) - 0.5 * math.pi)
        wave_b = 0.5 + 0.5 * math.sin(2.0 * math.pi * (t / 8.0) + 0.5 * math.pi)
        # Shape wave curves so crests swell broadly and troughs stay calm
        swell_deep = 0.30 + 0.70 * (wave_a ** 1.35)
        swell_surf = 0.12 + 0.88 * (0.65 * (wave_a ** 2.0) + 0.35 * (wave_b ** 2.0))

        raw[i] = rumble2 * 1.15 * swell_deep + surf2 * 0.45 * swell_surf

    cleaned = dc_block(raw, cutoff_hz=16.0)
    looped = equal_power_loop_crossfade(cleaned, NUM_SAMPLES, FADE_SAMPLES)
    return normalize_peak(looped, TARGET_PEAK)


def generate_pentatonic_chimes_and_drizzle(rng: random.Random) -> list[float]:
    """
    2. sound_rain.wav (Pentatonic Chimes & Drizzle):
    Very soft, sparse high-passed drizzle paired with gentle, resonant pentatonic
    bell/chime notes (523.25, 587.33, 659.25, 783.99, 880.0 Hz) with smooth exponential decay.
    """
    total_len = NUM_SAMPLES + FADE_SAMPLES

    # Very soft, sparse high-passed drizzle bed
    drizzle_raw = [0.0] * total_len
    hp_x_prev = 0.0
    hp_y_prev = 0.0
    r_hp = 1.0 - (2.0 * math.pi * 1100.0 / SAMPLE_RATE)
    a_drizzle_lp = one_pole_alpha(4200.0)
    drizzle_lp = 0.0

    for i in range(total_len):
        t = i / SAMPLE_RATE
        # Sparse soft rain texture (gentle density modulation)
        white = rng.uniform(-1.0, 1.0)
        # Occasional micro-droplet shimmer in drizzle
        if rng.random() < 0.015:
            white *= 1.6
        hp = white - hp_x_prev + r_hp * hp_y_prev
        hp_x_prev = white
        hp_y_prev = hp
        drizzle_lp += a_drizzle_lp * (hp - drizzle_lp)

        gentle_breeze = 0.75 + 0.25 * math.sin(2.0 * math.pi * (t / 16.0))
        drizzle_raw[i] = drizzle_lp * 0.045 * gentle_breeze

    drizzle_loop = equal_power_loop_crossfade(drizzle_raw, NUM_SAMPLES, FADE_SAMPLES)

    # Resonant pentatonic bell/chime notes wrapped circularly for seamless loop boundary
    pentatonic_freqs = [523.25, 587.33, 659.25, 783.99, 880.0]
    # Natural, spacious chime sequence across the 16s loop: (time_sec, freq_hz, amplitude)
    chime_events = [
        (0.75, pentatonic_freqs[0], 0.42),   # C5
        (3.20, pentatonic_freqs[2], 0.36),   # E5
        (5.55, pentatonic_freqs[4], 0.32),   # A5
        (8.10, pentatonic_freqs[3], 0.38),   # G5
        (10.65, pentatonic_freqs[1], 0.35),  # D5
        (13.15, pentatonic_freqs[2], 0.34),  # E5
    ]

    chime_buffer = [0.0] * NUM_SAMPLES
    chime_duration_samples = int(4.2 * SAMPLE_RATE)

    for start_sec, freq, amp in chime_events:
        start_idx = int(start_sec * SAMPLE_RATE)
        for j in range(chime_duration_samples):
            dt = j / SAMPLE_RATE
            # Smooth attack prevents mallet click; gentle exponential tail rings naturally
            attack = 1.0 - math.exp(-dt / 0.012)
            env_fund = attack * math.exp(-dt / 1.15)
            env_oct = attack * math.exp(-dt / 0.55)
            env_shimmer = attack * math.exp(-dt / 0.25)

            tone = (
                1.00 * env_fund * math.sin(2.0 * math.pi * freq * dt)
                + 0.22 * env_oct * math.sin(2.0 * math.pi * (2.0 * freq) * dt)
                + 0.06 * env_shimmer * math.sin(2.0 * math.pi * (3.0 * freq) * dt)
            )
            chime_buffer[(start_idx + j) % NUM_SAMPLES] += amp * tone

    combined = [drizzle_loop[i] + chime_buffer[i] for i in range(NUM_SAMPLES)]
    return normalize_peak(combined, TARGET_PEAK)


def soft_triangle_sine(phase: float) -> float:
    """Band-limited warm blend of sine and soft triangle harmonics."""
    tri = (8.0 / (math.pi ** 2)) * (
        math.sin(phase)
        - (1.0 / 9.0) * math.sin(3.0 * phase)
        + (1.0 / 25.0) * math.sin(5.0 * phase)
    )
    return 0.65 * math.sin(phase) + 0.35 * tri


def generate_lofi_chord_pad(rng: random.Random) -> list[float]:
    """
    3. sound_warm_hum.wav (Lo-Fi Ambient Chord Pad):
    Warm 4-chord progression (4s per chord: Fmaj7, Em7, Dm7, Cmaj7) synthesized using
    soft fundamental + octave + fifth sine/triangle harmonics with smooth crossfaded
    envelopes that wrap circularly across the 16-second loop.
    """
    # 4 chords x 4 seconds = 16 seconds
    chords = [
        # Fmaj7: F2, A3, C4, E4
        [87.31, 220.00, 261.63, 329.63],
        # Em7: E2, G3, B3, D4
        [82.41, 196.00, 246.94, 293.66],
        # Dm7: D2, F3, A3, C4
        [73.42, 174.61, 220.00, 261.63],
        # Cmaj7: C2, E3, G3, B3
        [65.41, 164.81, 196.00, 246.94],
    ]

    chord_len = 4 * SAMPLE_RATE
    xfade_len = int(1.25 * SAMPLE_RATE)  # 1.25s smooth overlap on each side
    total_chord_window = chord_len + xfade_len

    pad_buffer = [0.0] * NUM_SAMPLES

    for chord_idx, note_freqs in enumerate(chords):
        chord_start = chord_idx * chord_len - (xfade_len // 2)
        # Random gentle phase offsets per note so harmonics never spike together
        note_phases = [rng.uniform(0.0, 2.0 * math.pi) for _ in note_freqs]

        for j in range(total_chord_window):
            # Smooth raised-cosine fade-in & fade-out envelope
            if j < xfade_len:
                env = 0.5 * (1.0 - math.cos(math.pi * j / xfade_len))
            elif j >= total_chord_window - xfade_len:
                rem = total_chord_window - 1 - j
                env = 0.5 * (1.0 - math.cos(math.pi * rem / xfade_len))
            else:
                env = 1.0

            t = j / SAMPLE_RATE
            sample_val = 0.0
            for note_idx, freq in enumerate(note_freqs):
                base_phase = 2.0 * math.pi * freq * t + note_phases[note_idx]
                # Fundamental + soft octave (2*f) + soft fifth (1.5*f)
                fundamental = soft_triangle_sine(base_phase)
                octave = soft_triangle_sine(2.0 * base_phase)
                fifth = math.sin(1.5 * base_phase)
                note_weight = 1.25 if note_idx == 0 else 0.90
                sample_val += note_weight * (
                    0.68 * fundamental + 0.20 * octave + 0.12 * fifth
                )

            out_idx = (chord_start + j) % NUM_SAMPLES
            pad_buffer[out_idx] += env * (sample_val / len(note_freqs))

    # Apply a smooth circular two-pass low-pass filter for warm lo-fi velvet tone
    a_pad_lp = one_pole_alpha(780.0)
    lp1 = 0.0
    lp2 = 0.0
    # Warm up filter using the tail of pad_buffer so index 0 starts in steady state
    for i in range(NUM_SAMPLES - SAMPLE_RATE, NUM_SAMPLES):
        lp1 += a_pad_lp * (pad_buffer[i] - lp1)
        lp2 += a_pad_lp * (lp1 - lp2)

    filtered = [0.0] * NUM_SAMPLES
    for i in range(NUM_SAMPLES):
        lp1 += a_pad_lp * (pad_buffer[i] - lp1)
        lp2 += a_pad_lp * (lp1 - lp2)
        filtered[i] = lp2

    return normalize_peak(filtered, TARGET_PEAK)


def main() -> None:
    rng = random.Random(202612)

    generators = [
        ("sound_brown_noise.wav", generate_ocean_swell),
        ("sound_rain.wav", generate_pentatonic_chimes_and_drizzle),
        ("sound_warm_hum.wav", generate_lofi_chord_pad),
    ]

    for filename, generator in generators:
        filepath = os.path.join(RAW_DIR, filename)
        samples = generator(rng)
        write_mono_wav(filepath, samples)
        peak = max((abs(s) for s in samples), default=0.0)
        size_kb = os.path.getsize(filepath) / 1024.0
        print(
            f"Generated {filepath} "
            f"({len(samples)} samples, {DURATION_SECONDS}s, peak={peak:.2f}, {size_kb:.1f} KB)",
        )


if __name__ == "__main__":
    main()
