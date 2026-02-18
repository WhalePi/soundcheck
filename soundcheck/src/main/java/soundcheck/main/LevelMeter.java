package soundcheck.main;

import javax.sound.sampled.*;

/**
 * Captures audio from a device and calculates RMS and peak levels per channel
 */
public class LevelMeter implements Runnable {
    
    private TargetDataLine line;
    private AudioFormat format;
    private volatile boolean running;
    
    private int numChannels;
    private volatile double[] rmsLevels;      // RMS level in dB per channel
    private volatile double[] peakLevels;     // Peak level in dB per channel
    private volatile double[] rawRms;         // Raw RMS (0-1) per channel
    private volatile double[] rawPeak;        // Raw Peak (0-1) per channel
    private double[] peakHold;                // Peak hold per channel
    private long[] peakHoldTime;              // Peak hold time per channel
    
    private Thread captureThread;
    private int bufferSize;
    
    private static final long PEAK_HOLD_MS = 1500;
    private static final double PEAK_DECAY_RATE = 0.02;
    
    public LevelMeter(TargetDataLine line, AudioFormat format) {
        this.line = line;
        this.format = format;
        this.numChannels = format.getChannels();
        this.bufferSize = (int) (format.getSampleRate() * format.getFrameSize() / 20); // 50ms buffer
        this.running = false;
        
        // Initialize arrays for each channel
        rmsLevels = new double[numChannels];
        peakLevels = new double[numChannels];
        rawRms = new double[numChannels];
        rawPeak = new double[numChannels];
        peakHold = new double[numChannels];
        peakHoldTime = new long[numChannels];
        
        for (int ch = 0; ch < numChannels; ch++) {
            rmsLevels[ch] = -60.0;
            peakLevels[ch] = -60.0;
            peakHold[ch] = 0;
        }
    }
    
    /**
     * Get number of channels
     */
    public int getNumChannels() {
        return numChannels;
    }
    
    /**
     * Start capturing audio
     */
    public void start() throws LineUnavailableException {
        if (running) return;
        
        line.open(format, bufferSize * 4);
        line.start();
        running = true;
        
        captureThread = new Thread(this, "LevelMeter-Capture");
        captureThread.setDaemon(true);
        captureThread.start();
    }
    
    /**
     * Stop capturing audio
     */
    public void stop() {
        running = false;
        if (captureThread != null) {
            try {
                captureThread.join(1000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        if (line != null && line.isOpen()) {
            line.stop();
            line.close();
        }
    }
    
    @Override
    public void run() {
        byte[] buffer = new byte[bufferSize];
        
        while (running) {
            int bytesRead = line.read(buffer, 0, buffer.length);
            if (bytesRead > 0) {
                processBuffer(buffer, bytesRead);
            }
        }
    }
    
    /**
     * Process audio buffer to calculate levels for each channel
     */
    private void processBuffer(byte[] buffer, int bytesRead) {
        int bytesPerSample = format.getSampleSizeInBits() / 8;
        int frameSize = bytesPerSample * numChannels;
        int framesRead = bytesRead / frameSize;
        
        double[] sumSquares = new double[numChannels];
        double[] maxSample = new double[numChannels];
        
        for (int frame = 0; frame < framesRead; frame++) {
            for (int ch = 0; ch < numChannels; ch++) {
                int offset = frame * frameSize + ch * bytesPerSample;
                double sample = extractSample(buffer, offset, bytesPerSample);
                
                sumSquares[ch] += sample * sample;
                maxSample[ch] = Math.max(maxSample[ch], Math.abs(sample));
            }
        }
        
        long now = System.currentTimeMillis();
        
        for (int ch = 0; ch < numChannels; ch++) {
            // Calculate RMS
            rawRms[ch] = Math.sqrt(sumSquares[ch] / framesRead);
            rawPeak[ch] = maxSample[ch];
            
            // Convert to dB (with floor at -60dB)
            rmsLevels[ch] = Math.max(-60, 20 * Math.log10(Math.max(rawRms[ch], 1e-10)));
            peakLevels[ch] = Math.max(-60, 20 * Math.log10(Math.max(rawPeak[ch], 1e-10)));
            
            // Update peak hold
            if (rawPeak[ch] > peakHold[ch]) {
                peakHold[ch] = rawPeak[ch];
                peakHoldTime[ch] = now;
            } else if (now - peakHoldTime[ch] > PEAK_HOLD_MS) {
                peakHold[ch] = Math.max(0, peakHold[ch] - PEAK_DECAY_RATE);
            }
        }
    }
    
    /**
     * Extract a normalized sample (-1 to 1) from buffer
     */
    private double extractSample(byte[] buffer, int offset, int bytesPerSample) {
        if (offset + bytesPerSample > buffer.length) return 0;
        
        if (bytesPerSample == 2) {
            // 16-bit audio
            int sample;
            if (format.isBigEndian()) {
                sample = (buffer[offset] << 8) | (buffer[offset + 1] & 0xFF);
            } else {
                sample = (buffer[offset + 1] << 8) | (buffer[offset] & 0xFF);
            }
            return sample / 32768.0;
        } else if (bytesPerSample == 1) {
            // 8-bit audio
            int sample = buffer[offset] & 0xFF;
            return (sample - 128) / 128.0;
        }
        return 0;
    }
    
    // Getters for specific channel
    public double getRmsLevel(int channel) { 
        return (channel >= 0 && channel < numChannels) ? rmsLevels[channel] : -60.0; 
    }
    
    public double getPeakLevel(int channel) { 
        return (channel >= 0 && channel < numChannels) ? peakLevels[channel] : -60.0; 
    }
    
    public double getPeakHold(int channel) { 
        return (channel >= 0 && channel < numChannels) ? peakHold[channel] : 0; 
    }
    
    // Legacy getters (return channel 0 for compatibility)
    public double getRmsLevel() { return getRmsLevel(0); }
    public double getPeakLevel() { return getPeakLevel(0); }
    public double getPeakHold() { return getPeakHold(0); }
    
    public boolean isRunning() { return running; }
}