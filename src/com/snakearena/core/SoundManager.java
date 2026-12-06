package com.snakearena.core;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.SourceDataLine;
import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Quan ly SFX procedural va nhac nen theo tung map. */
public final class SoundManager {
    private static final float SAMPLE_RATE = 22050f;
    private static final ExecutorService soundPool = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SoundThread");
        t.setDaemon(true);
        return t;
    });

    private static volatile boolean soundEnabled = true;
    private static Clip backgroundMusicClip;
    private static String currentBackgroundMusic;
    private static boolean backgroundMusicShouldRun;

    private SoundManager() {}

    public static synchronized void setSoundEnabled(boolean enabled) {
        soundEnabled = enabled;
        if (!enabled) pauseBackgroundMusic();
        else if (backgroundMusicShouldRun) resumeBackgroundMusic();
    }

    public static boolean isSoundEnabled() { return soundEnabled; }

    /** Phat lap vo han nhac nen tu classpath, vi du /audio/forest.wav. */
    public static synchronized void playBackgroundMusic(String resourcePath) {
        if (resourcePath == null || resourcePath.isBlank()) {
            stopBackgroundMusic();
            return;
        }
        if (resourcePath.equals(currentBackgroundMusic) && backgroundMusicClip != null) {
            backgroundMusicShouldRun = true;
            if (soundEnabled && !backgroundMusicClip.isRunning()) {
                backgroundMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
            }
            return;
        }
        closeBackgroundMusic();
        currentBackgroundMusic = resourcePath;
        backgroundMusicShouldRun = true;
        if (!soundEnabled) return;

        InputStream raw = SoundManager.class.getResourceAsStream(resourcePath);
        if (raw == null) {
            File fallbackFile = new File("resources" + resourcePath);
            if (fallbackFile.exists() && fallbackFile.isFile()) {
                try {
                    raw = new FileInputStream(fallbackFile);
                } catch (Exception e) {
                    System.err.println("Khong the mo file fallback " + fallbackFile.getPath() + ": " + e.getMessage());
                }
            }
        }

        if (raw == null) {
            System.err.println("Khong tim thay nhac nen: " + resourcePath);
            currentBackgroundMusic = null;
            backgroundMusicShouldRun = false;
            return;
        }

        try (InputStream streamToClose = raw;
             AudioInputStream audio = AudioSystem.getAudioInputStream(new BufferedInputStream(streamToClose))) {
            backgroundMusicClip = AudioSystem.getClip();
            backgroundMusicClip.open(audio);
            backgroundMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
        } catch (Exception e) {
            System.err.println("Khong the phat nhac nen " + resourcePath + ": " + e.getMessage());
            closeBackgroundMusic();
            currentBackgroundMusic = null;
            backgroundMusicShouldRun = false;
        }
    }

    public static synchronized void pauseBackgroundMusic() {
        backgroundMusicShouldRun = true;
        if (backgroundMusicClip != null && backgroundMusicClip.isRunning()) {
            backgroundMusicClip.stop();
        }
    }

    public static synchronized void resumeBackgroundMusic() {
        if (!soundEnabled || !backgroundMusicShouldRun || backgroundMusicClip == null) return;
        backgroundMusicClip.loop(Clip.LOOP_CONTINUOUSLY);
    }

    public static synchronized void stopBackgroundMusic() {
        backgroundMusicShouldRun = false;
        closeBackgroundMusic();
        currentBackgroundMusic = null;
    }

    private static void closeBackgroundMusic() {
        if (backgroundMusicClip != null) {
            backgroundMusicClip.stop();
            backgroundMusicClip.close();
            backgroundMusicClip = null;
        }
    }

    public static synchronized void shutdown() {
        stopBackgroundMusic();
        soundPool.shutdown();
    }

    public static void playEat() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(520, 880, 70, 0.4f, WaveType.SQUARE));
    }
    public static void playDash() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(300, 150, 90, 0.35f, WaveType.NOISE));
    }
    public static void playHit() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(250, 80, 110, 0.45f, WaveType.SAWTOOTH));
    }
    public static void playEvolve() {
        if (!soundEnabled) return;
        soundPool.submit(() -> {
            int[] notes = {440, 554, 659, 880};
            for (int note : notes) playTone(note, 65, 0.5f, WaveType.TRIANGLE);
        });
    }
    public static void playEagle() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(950, 550, 180, 0.45f, WaveType.SAWTOOTH));
    }
    public static void playEagleDive() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(850, 180, 240, 0.5f, WaveType.SAWTOOTH));
    }
    public static void playVenomSpit() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(680, 240, 120, 0.45f, WaveType.SAWTOOTH));
    }
    public static void playRattleTail() {
        if (!soundEnabled) return;
        soundPool.submit(() -> {
            for (int i = 0; i < 4; i++) playTone(850 + (i % 2) * 350, 32, 0.45f, WaveType.NOISE);
        });
    }
    public static void playGameOver() {
        if (!soundEnabled) return;
        soundPool.submit(() -> {
            int[] notes = {350, 310, 260, 190};
            for (int note : notes) playTone(note, 120, 0.5f, WaveType.SQUARE);
        });
    }
    public static void playVictory() {
        if (!soundEnabled) return;
        soundPool.submit(() -> {
            int[] notes = {523, 659, 784, 1046, 1318, 1568};
            int[] durations = {90, 90, 90, 120, 120, 360};
            for (int i = 0; i < notes.length; i++) playTone(notes[i], durations[i], 0.55f, WaveType.TRIANGLE);
        });
    }
    public static void playButtonClick() {
        if (!soundEnabled) return;
        soundPool.submit(() -> playToneSweep(440, 660, 45, 0.35f, WaveType.SQUARE));
    }
    /**
    * Am thanh dung nham soi va boc chay.
    */
    public static void playLava() {
        if (!soundEnabled) return;

        soundPool.submit(() -> {
            playTone(140, 220, 0.26f, WaveType.NOISE);
            playToneSweep(110, 65, 180, 0.18f, WaveType.TRIANGLE);
        });
    }

    /**
     * Am thanh no thien thach 8-bit cho VolcanoStage.
     */
    public static void playMeteorExplosion() {
        if (!soundEnabled) return;
        soundPool.submit(() -> {
            int durationMs = 340;
            int numSamples = (int) (SAMPLE_RATE * (durationMs / 1000.0));
            byte[] buffer = new byte[numSamples];
            for (int i = 0; i < numSamples; i++) {
                double progress = (double) i / numSamples;
                double time = i / SAMPLE_RATE;
                double freq = 170.0 - 134.0 * progress;
                double rumble = generateSample(WaveType.SAWTOOTH, freq, time);
                double crackle = generateSample(WaveType.NOISE, freq, time);
                double mix = rumble * 0.45 + crackle * 0.55;
                double env = Math.pow(1.0 - progress, 1.35);
                buffer[i] = (byte) Math.max(-127, Math.min(127, mix * env * 0.52 * 127.0));
            }
            writeAudio(buffer);
        });
    }

    private enum WaveType { SQUARE, TRIANGLE, SAWTOOTH, NOISE }
    private static void playTone(int frequency, int durationMs, float volume, WaveType wave) {
        try {
            int numSamples = (int) (SAMPLE_RATE * (durationMs / 1000.0));
            byte[] buffer = new byte[numSamples];
            for (int i = 0; i < numSamples; i++) {
                double time = i / SAMPLE_RATE;
                double sample = generateSample(wave, frequency, time);
                double envelope = 1.0;
                if (i < numSamples * 0.1) envelope = (double) i / (numSamples * 0.1);
                else if (i > numSamples * 0.7) envelope = (double) (numSamples - i) / (numSamples * 0.3);
                buffer[i] = (byte) (sample * envelope * volume * 127);
            }
            writeAudio(buffer);
        } catch (Exception ignored) {}
    }
    private static void playToneSweep(int startFreq, int endFreq, int durationMs, float volume, WaveType wave) {
        try {
            int numSamples = (int) (SAMPLE_RATE * (durationMs / 1000.0));
            byte[] buffer = new byte[numSamples];
            for (int i = 0; i < numSamples; i++) {
                double progress = (double) i / numSamples;
                double freq = startFreq + (endFreq - startFreq) * progress;
                double sample = generateSample(wave, freq, i / SAMPLE_RATE);
                buffer[i] = (byte) (sample * (1.0 - progress) * volume * 127);
            }
            writeAudio(buffer);
        } catch (Exception ignored) {}
    }
    private static double generateSample(WaveType wave, double freq, double time) {
        double cycle = (time * freq) % 1.0;
        return switch (wave) {
            case SQUARE -> cycle < 0.5 ? 1.0 : -1.0;
            case TRIANGLE -> 2.0 * Math.abs(2.0 * cycle - 1.0) - 1.0;
            case SAWTOOTH -> 2.0 * cycle - 1.0;
            case NOISE -> (Math.random() * 2.0) - 1.0;
        };
    }
    private static void writeAudio(byte[] buffer) {
        if (buffer == null || buffer.length == 0) return;
        try {
            // Chuyen 22050Hz 8-bit mono -> 44100Hz 16-bit stereo de tuong thich tot hon voi Windows 11 / Realtek / Spatial Audio
            byte[] pcm16Stereo = new byte[buffer.length * 8];
            int outIdx = 0;
            for (int i = 0; i < buffer.length; i++) {
                short sample16 = (short) (buffer[i] << 8);
                byte lo = (byte) (sample16 & 0xFF);
                byte hi = (byte) ((sample16 >> 8) & 0xFF);
                for (int rep = 0; rep < 2; rep++) {
                    pcm16Stereo[outIdx++] = lo;
                    pcm16Stereo[outIdx++] = hi;
                    pcm16Stereo[outIdx++] = lo;
                    pcm16Stereo[outIdx++] = hi;
                }
            }
            AudioFormat format = new AudioFormat(SAMPLE_RATE * 2f, 16, 2, true, false);
            try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
                line.open(format, pcm16Stereo.length);
                line.start();
                line.write(pcm16Stereo, 0, pcm16Stereo.length);
                line.drain();
            }
        } catch (Exception ignored) {}
    }
}