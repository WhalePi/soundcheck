package soundcheck.main;

import java.io.PrintStream;

/**
 * Renders level meters in the terminal with emojis and colors.
 * Uses ANSI escape codes for dynamic updates without scrolling.
 */
public class TerminalDisplay {
    
    private static final int METER_WIDTH = 50;
    private static final double MIN_DB = -60.0;
    private static final double MAX_DB = 0.0;
    
    // ANSI escape codes
    private static final String ESC = "\033[";
    private static final String CLEAR_SCREEN = ESC + "2J";
    private static final String CURSOR_HOME = ESC + "H";
    private static final String HIDE_CURSOR = ESC + "?25l";
    private static final String SHOW_CURSOR = ESC + "?25h";
    private static final String CLEAR_LINE = ESC + "2K";
    
    // Emoji characters for visual appeal
    private static final String SPEAKER = "🔊";
    private static final String MICROPHONE = "🎤";
    private static final String FIRE = "🔥";
    private static final String CHECKMARK = "✅";
    private static final String WARNING = "⚠️";
    private static final String SOUND_WAVE = "🎵";
    private static final String BLOCK_FULL = "█";
    private static final String BLOCK_LIGHT = "░";
    private static final String PEAK_MARKER = "▏";
    
    private PrintStream out;
    private String deviceName;
    private int numChannels;
    private StringBuilder frameBuffer;
    
    // Channel labels
    private static final String[] CHANNEL_LABELS = {"L", "R", "C", "LFE", "LS", "RS", "7", "8"};
    
    public TerminalDisplay(PrintStream out) {
        this.out = out;
        this.deviceName = "Unknown";
        this.numChannels = 1;
        this.frameBuffer = new StringBuilder(4096);
    }
    
    public void setDeviceName(String name) {
        this.deviceName = name;
    }
    
    public void setNumChannels(int channels) {
        this.numChannels = channels;
    }
    
    /**
     * Clear terminal screen
     */
    public void clearScreen() {
        out.print(CLEAR_SCREEN + CURSOR_HOME);
        out.flush();
    }
    
    /**
     * Hide cursor for cleaner display
     */
    public void hideCursor() {
        out.print(HIDE_CURSOR);
        out.flush();
    }
    
    /**
     * Show cursor
     */
    public void showCursor() {
        out.print(SHOW_CURSOR);
        out.flush();
    }
    
    /**
     * Clear current line and write text
     */
    private void writeLine(String text) {
        frameBuffer.append(CLEAR_LINE).append(text).append("\n");
    }
    
    /**
     * Get channel label
     */
    private String getChannelLabel(int channel) {
        if (numChannels == 1) {
            return "M"; // Mono
        } else if (channel < CHANNEL_LABELS.length) {
            return CHANNEL_LABELS[channel];
        } else {
            return String.valueOf(channel + 1);
        }
    }
    
    /**
     * Render complete frame with header and meters for all channels
     */
    public void renderFrame(double[] rmsLevels, double[] peakLevels, double[] peakHolds) {
        frameBuffer.setLength(0); // Clear buffer
        
        // Move cursor to home position
        frameBuffer.append(CURSOR_HOME);
        
        // Header
        writeLine("");
        writeLine("  " + SOUND_WAVE + " ════════════════════════════════════════════════════════════ " + SOUND_WAVE);
        writeLine("  " + MICROPHONE + "  SOUND CHECK - Audio Level Meter");
        writeLine("  " + SOUND_WAVE + " ════════════════════════════════════════════════════════════ " + SOUND_WAVE);
        writeLine("");
        writeLine("  " + SPEAKER + " Device: " + truncateString(deviceName, 50));
        writeLine("  📊 Channels: " + numChannels + (numChannels == 1 ? " (Mono)" : numChannels == 2 ? " (Stereo)" : ""));
        writeLine("");
        
        // Render meter for each channel
        for (int ch = 0; ch < numChannels; ch++) {
            double rmsDb = rmsLevels[ch];
            double peakDb = peakLevels[ch];
            double peakHold = peakHolds[ch];
            
            renderChannelMeter(ch, rmsDb, peakDb, peakHold);
        }
        
        // Footer
        writeLine("");
        writeLine("  " + SOUND_WAVE + " Tap your microphone to test levels");
        writeLine("");
        writeLine("  Press Ctrl+C to exit");
        writeLine("");
        
        // Output entire frame at once
        out.print(frameBuffer.toString());
        out.flush();
    }
    
    /**
     * Render a single channel meter
     */
    private void renderChannelMeter(int channel, double rmsDb, double peakDb, double peakHold) {
        String label = getChannelLabel(channel);
        String statusEmoji = getStatusEmoji(peakDb);
        
        // Calculate positions
        int rmsPos = dbToPosition(rmsDb);
        int holdPos = dbToPosition(20 * Math.log10(Math.max(peakHold, 1e-10)));
        
        // Build the meter bar
        StringBuilder meter = new StringBuilder();
        for (int i = 0; i < METER_WIDTH; i++) {
            if (i == holdPos && holdPos > 0 && holdPos > rmsPos) {
                meter.append(PEAK_MARKER);
            } else if (i < rmsPos) {
                meter.append(BLOCK_FULL);
            } else {
                meter.append(BLOCK_LIGHT);
            }
        }
        
        // Channel header
        writeLine(String.format("  ┌─ Ch %s ─────────────────────────────────────────────────────────┐", label));
        
        // Meter bar with status
        writeLine(String.format("  │ %s [%s] │", statusEmoji, meter.toString()));
        
        // dB scale and values
        writeLine(String.format("  │    -60       -40       -20      -10    -6  -3  0  dB           │"));
        writeLine(String.format("  │    RMS: %7.1f dB    Peak: %7.1f dB                         │", rmsDb, peakDb));
        
        // Channel footer
        writeLine("  └──────────────────────────────────────────────────────────────────┘");
    }
    
    /**
     * Get status emoji based on level
     */
    private String getStatusEmoji(double peakDb) {
        if (peakDb > -1) {
            return FIRE;
        } else if (peakDb > -6) {
            return WARNING;
        } else if (peakDb > -20) {
            return CHECKMARK;
        } else {
            return "📉";
        }
    }
    
    /**
     * Convert dB to meter position
     */
    private int dbToPosition(double db) {
        db = Math.max(MIN_DB, Math.min(MAX_DB, db));
        return (int) ((db - MIN_DB) / (MAX_DB - MIN_DB) * METER_WIDTH);
    }
    
    /**
     * Print device selection menu
     */
    public void printDeviceMenu(java.util.List<String> devices) {
        clearScreen();
        out.println();
        out.println("  " + SOUND_WAVE + " ════════════════════════════════════════════════════════════ " + SOUND_WAVE);
        out.println("  " + MICROPHONE + "  SOUND CHECK - Select Audio Input Device");
        out.println("  " + SOUND_WAVE + " ════════════════════════════════════════════════════════════ " + SOUND_WAVE);
        out.println();
        
        if (devices.isEmpty()) {
            out.println("  " + WARNING + " No audio input devices found!");
            out.println();
            out.println("  Make sure your microphone is connected and try again.");
        } else {
            out.println("  Available input devices:");
            out.println();
            for (int i = 0; i < devices.size(); i++) {
                out.printf("    [%d] %s %s%n", i + 1, SPEAKER, truncateString(devices.get(i), 50));
            }
            out.println();
            out.println("    [0] 🚪 Exit");
        }
        out.println();
    }
    
    /**
     * Print error message
     */
    public void printError(String message) {
        out.println();
        out.println("  " + WARNING + " Error: " + message);
        out.println();
    }
    
    /**
     * Print success message
     */
    public void printSuccess(String message) {
        out.println();
        out.println("  " + CHECKMARK + " " + message);
        out.println();
    }
    
    /**
     * Truncate string to max length
     */
    private String truncateString(String str, int maxLen) {
        if (str == null) return "Unknown";
        if (str.length() <= maxLen) return str;
        return str.substring(0, maxLen - 3) + "...";
    }
    
    /**
     * Print goodbye message
     */
    public void printGoodbye() {
        out.println();
        out.println("  " + SOUND_WAVE + " Thanks for using Sound Check! " + SOUND_WAVE);
        out.println();
    }
}