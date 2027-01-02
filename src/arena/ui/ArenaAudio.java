package arena.ui;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.LineUnavailableException;
import javax.sound.sampled.SourceDataLine;

/**
 * Synthesizes and plays a calm, seamlessly looping ambient soundtrack off the UI thread
 * using pure Java {@code javax.sound.sampled} (zero external assets or libraries).
 * Gracefully degrades to silent operation when no audio device is available.
 */
final class ArenaAudio {
    private static final float SAMPLE_RATE = 22050f;
    private static final int LOOP_SECONDS = 16;
    private static final int TOTAL_SAMPLES = (int) (SAMPLE_RATE * LOOP_SECONDS);
    private static final int CHUNK_BYTES = 2048;

    private volatile boolean muted = false;
    private volatile boolean running = false;
    private volatile boolean available = true;
    private Thread audioThread;

    boolean isMuted() {
        return muted;
    }

    boolean isAvailable() {
        return available;
    }

    void toggleMuted() {
        muted = !muted;
    }

    void setMuted(boolean muted) {
        this.muted = muted;
    }

    synchronized void start() {
        if (running) {
            return;
        }
        running = true;
        audioThread = new Thread(this::runLoop, "ElementalArena-Audio");
        audioThread.setDaemon(true);
        audioThread.start();
    }

    synchronized void stop() {
        running = false;
        if (audioThread != null) {
            audioThread.interrupt();
            audioThread = null;
        }
    }

    private void runLoop() {
        SourceDataLine line = null;
        try {
            AudioFormat format = new AudioFormat(SAMPLE_RATE, 16, 1, true, false);
            line = AudioSystem.getSourceDataLine(format);
            line.open(format, CHUNK_BYTES * 4);
            line.start();

            byte[] pcmLoop = synthesizeLoopPcm();
            byte[] chunk = new byte[CHUNK_BYTES];
            int pos = 0;
            float currentGain = muted ? 0f : 1f;

            while (running) {
                int len = Math.min(CHUNK_BYTES, pcmLoop.length - pos);
                // Smooth gain ramp per sample to prevent clicks when toggling mute.
                float targetGain = muted ? 0f : 1f;
                for (int i = 0; i < len; i += 2) {
                    currentGain += (targetGain - currentGain) * 0.004f;
                    int lo = pcmLoop[pos + i] & 0xFF;
                    int hi = pcmLoop[pos + i + 1];
                    short sample = (short) ((hi << 8) | lo);
                    short scaled = (short) Math.round(sample * currentGain);
                    chunk[i] = (byte) (scaled & 0xFF);
                    chunk[i + 1] = (byte) ((scaled >> 8) & 0xFF);
                }
                line.write(chunk, 0, len);
                pos += len;
                if (pos >= pcmLoop.length) {
                    pos = 0;
                }
            }
        } catch (LineUnavailableException | IllegalArgumentException | SecurityException ex) {
            available = false;
        } finally {
            if (line != null) {
                try {
                    line.stop();
                    line.flush();
                    line.close();
                } catch (Exception ignored) {
                    // Best-effort cleanup on shutdown.
                }
            }
            running = false;
        }
    }

    /**
     * Synthesizes a 16-second ambient D-Dorian loop using circular wrap-around mixing
     * so chord tails and arpeggio decays cross the loop seam with zero clicks.
     */
    static byte[] synthesizeLoopPcm() {
        double[] mix = new double[TOTAL_SAMPLES];

        // Four calm 4-second chords: Dm7 -> BbMaj7 -> C6 -> Am7
        double[][] chords = {
                {146.83, 174.61, 220.00, 261.63}, // Dm7 (D3, F3, A3, C4)
                {116.54, 146.83, 174.61, 220.00}, // BbMaj7 (Bb2, D3, F3, A3)
                {130.81, 164.81, 196.00, 220.00}, // C6 (C3, E3, G3, A3)
                {110.00, 130.81, 164.81, 196.00}  // Am7 (A2, C3, E3, G3)
        };
        int[] arpPattern = {0, 2, 1, 3, 2, 1, 3, 0};

        int barSamples = TOTAL_SAMPLES / 4;
        for (int bar = 0; bar < 4; bar++) {
            int barStart = bar * barSamples;
            double[] chord = chords[bar];

            // Warm breathing pad (with 0.6s overlap wrapped modulo TOTAL_SAMPLES).
            int padLen = barSamples + (int) (0.6 * SAMPLE_RATE);
            for (int n = 0; n < padLen; n++) {
                double t = n / SAMPLE_RATE;
                double progress = (double) n / padLen;
                double env = Math.sin(Math.PI * progress);
                env = env * env; // very soft attack & release
                double lfo = 0.88 + 0.12 * Math.sin(2.0 * Math.PI * 0.25 * t);

                double sample = 0.0;
                for (int v = 0; v < chord.length; v++) {
                    double freq = chord[v];
                    sample += 0.65 * Math.sin(2.0 * Math.PI * freq * t);
                    sample += 0.15 * Math.sin(2.0 * Math.PI * freq * 2.0 * t);
                }
                int idx = (barStart + n) % TOTAL_SAMPLES;
                mix[idx] += (sample / chord.length) * env * lfo * 0.28;
            }

            // Gentle celesta/harp arpeggio notes wrapping cleanly around the seam.
            int stepSamples = barSamples / arpPattern.length;
            int noteLen = (int) (1.8 * SAMPLE_RATE);
            for (int step = 0; step < arpPattern.length; step++) {
                double baseFreq = chord[arpPattern[step]] * 2.0; // octave up for clarity
                int noteStart = barStart + step * stepSamples;
                for (int n = 0; n < noteLen; n++) {
                    double t = n / SAMPLE_RATE;
                    double attack = Math.min(1.0, t / 0.02);
                    double decay = Math.exp(-t * 2.6);
                    double val = Math.sin(2.0 * Math.PI * baseFreq * t)
                            + 0.28 * Math.sin(2.0 * Math.PI * baseFreq * 2.0 * t) * Math.exp(-t * 4.5);
                    int idx = (noteStart + n) % TOTAL_SAMPLES;
                    mix[idx] += val * attack * decay * 0.095;
                }
            }
        }

        // Normalize gently to calm background level.
        double peak = 0.001;
        for (double v : mix) {
            peak = Math.max(peak, Math.abs(v));
        }
        double norm = Math.min(1.0, 0.42 / peak);

        byte[] pcm = new byte[TOTAL_SAMPLES * 2];
        for (int i = 0; i < TOTAL_SAMPLES; i++) {
            double clamped = Math.max(-1.0, Math.min(1.0, mix[i] * norm));
            short s = (short) Math.round(clamped * 32767.0);
            pcm[i * 2] = (byte) (s & 0xFF);
            pcm[i * 2 + 1] = (byte) ((s >> 8) & 0xFF);
        }
        return pcm;
    }
}
