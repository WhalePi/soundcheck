package soundcheck.main;

import java.io.PrintStream;

/**
 * Renders level meters in the terminal.
 * Uses ANSI escape codes for dynamic updates without scrolling.
 * ASCII-only for maximum compatibility (Raspberry Pi, etc.)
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
    private static final String CLEAR_TO_END = ESC + "J";  // Clear from cursor to end of screen
    
    // ANSI color codes (compatible with Raspberry Pi)
    private static final String COLOR_RESET = ESC + "0m";
    private static final String COLOR_RED = ESC + "91m";      // Bright red
    private static final String COLOR_GREEN = ESC + "92m";    // Bright green
    private static final String COLOR_YELLOW = ESC + "93m";   // Bright yellow
    private static final String COLOR_BLUE = ESC + "94m";     // Bright blue
    private static final String COLOR_CYAN = ESC + "96m";     // Bright cyan
    private static final String COLOR_WHITE = ESC + "97m";    // Bright white
    private static final String COLOR_GRAY = ESC + "90m";     // Bright black (gray)
    private static final String COLOR_BOLD = ESC + "1m";      // Bold
    private static final String COLOR_DIM = ESC + "2m";       // Dim
    
    // ASCII characters for meter display
    private static final String BLOCK_FULL = "\u2588";  // █ solid block
    private static final String BLOCK_LIGHT = "\u2591"; // ░ light shade
    private static final String PEAK_MARKER = "|";
    
    // Status indicators (ASCII)
    private static final String STATUS_CLIP = "[CLIP]";
    private static final String STATUS_HIGH = "[HIGH]";
    private static final String STATUS_GOOD = "[ OK ]";
    private static final String STATUS_LOW  = "[LOW ]";
    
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
        writeLine(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        writeLine(COLOR_CYAN + "  |" + COLOR_BOLD + COLOR_WHITE + "              SOUND CHECK - Audio Level Meter               " + COLOR_RESET + COLOR_CYAN + "|" + COLOR_RESET);
        writeLine(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        writeLine("");
        writeLine(COLOR_BOLD + "  Device: " + COLOR_RESET + truncateString(deviceName, 50));
        writeLine(COLOR_BOLD + "  Channels: " + COLOR_RESET + numChannels + (numChannels == 1 ? " (Mono)" : numChannels == 2 ? " (Stereo)" : ""));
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
        writeLine(COLOR_DIM + "  Tap your microphone to test levels" + COLOR_RESET);
        writeLine("");
        writeLine(COLOR_DIM + "  Press Ctrl+C to exit" + COLOR_RESET);
        writeLine("");
        
        // Clear any remaining lines below our content
        frameBuffer.append(CLEAR_TO_END);
        
        // Output entire frame at once
        out.print(frameBuffer.toString());
        out.flush();
    }
    
    /**
     * Render a single channel meter
     */
    private void renderChannelMeter(int channel, double rmsDb, double peakDb, double peakHold) {
        String label = getChannelLabel(channel);
        String status = getStatusText(peakDb);
        String statusColor = getStatusColor(peakDb);
        
        // Calculate positions
        int rmsPos = dbToPosition(rmsDb);
        int holdPos = dbToPosition(20 * Math.log10(Math.max(peakHold, 1e-10)));
        
        // Build the meter bar with color gradient
        StringBuilder meter = new StringBuilder();
        for (int i = 0; i < METER_WIDTH; i++) {
            String color = getMeterColor(i, METER_WIDTH);
            
            if (i == holdPos && holdPos > 0 && holdPos > rmsPos) {
                meter.append(color).append(PEAK_MARKER).append(COLOR_RESET);
            } else if (i < rmsPos) {
                meter.append(color).append(BLOCK_FULL).append(COLOR_RESET);
            } else {
                meter.append(COLOR_DIM).append(BLOCK_LIGHT).append(COLOR_RESET);
            }
        }
        
        // Channel header
        writeLine(String.format(COLOR_CYAN + "  +-- Ch %s ----------------------------------------------------------+" + COLOR_RESET, label));
        
        // Meter bar with status
        writeLine(String.format(COLOR_CYAN + "  |" + COLOR_RESET + " %s%s%s " + COLOR_CYAN + "[" + COLOR_RESET + "%s" + COLOR_CYAN + "]" + COLOR_RESET + " " + COLOR_CYAN + "|" + COLOR_RESET, 
            statusColor, status, COLOR_RESET, meter.toString()));
        
        // dB scale and values
        writeLine(String.format(COLOR_CYAN + "  |" + COLOR_RESET + COLOR_DIM + "       -60       -40       -20      -10    -6  -3  0  dB        " + COLOR_RESET + COLOR_CYAN + "|" + COLOR_RESET));
        writeLine(String.format(COLOR_CYAN + "  |" + COLOR_RESET + "       RMS: %7.1f dB    Peak: %7.1f dB                      " + COLOR_CYAN + "|" + COLOR_RESET, rmsDb, peakDb));
        
        // Channel footer
        writeLine(COLOR_CYAN + "  +------------------------------------------------------------------+" + COLOR_RESET);
    }
    
    /**
     * Get color for meter position based on dB level
     */
    private String getMeterColor(int position, int totalWidth) {
        double percentage = (double) position / totalWidth;
        
        if (percentage > 0.95) {  // > -3 dB
            return COLOR_RED;
        } else if (percentage > 0.90) {  // > -6 dB
            return COLOR_YELLOW;
        } else if (percentage > 0.67) {  // > -20 dB
            return COLOR_GREEN;
        } else {
            return COLOR_GREEN;  // Lower levels still green but will be dimmer
        }
    }
    
    /**
     * Get status text based on level
     */
    private String getStatusText(double peakDb) {
        if (peakDb > -1) {
            return STATUS_CLIP;
        } else if (peakDb > -6) {
            return STATUS_HIGH;
        } else if (peakDb > -20) {
            return STATUS_GOOD;
        } else {
            return STATUS_LOW;
        }
    }
    
    /**
     * Get status color based on level
     */
    private String getStatusColor(double peakDb) {
        if (peakDb > -1) {
            return COLOR_BOLD + COLOR_RED;  // CLIP - bold red
        } else if (peakDb > -6) {
            return COLOR_YELLOW;  // HIGH - yellow
        } else if (peakDb > -20) {
            return COLOR_GREEN;  // GOOD - green
        } else {
            return COLOR_GRAY;  // LOW - gray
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
        out.println(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        out.println(COLOR_CYAN + "  |" + COLOR_BOLD + COLOR_WHITE + "         SOUND CHECK - Select Audio Input Device            " + COLOR_RESET + COLOR_CYAN + "|" + COLOR_RESET);
        out.println(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        out.println();
        
        if (devices.isEmpty()) {
            out.println(COLOR_RED + "  [!] No audio input devices found!" + COLOR_RESET);
            out.println();
            out.println("  Make sure your microphone is connected and try again.");
        } else {
            out.println(COLOR_BOLD + "  Available input devices:" + COLOR_RESET);
            out.println();
            for (int i = 0; i < devices.size(); i++) {
                out.printf("    " + COLOR_GREEN + "[%d]" + COLOR_RESET + " %s%n", i + 1, truncateString(devices.get(i), 50));
            }
            out.println();
            out.println("    " + COLOR_GRAY + "[0] Exit" + COLOR_RESET);
        }
        out.println();
    }
    
    /**
     * Print sample rate selection menu
     */
    public void printSampleRateMenu(String deviceName, float[] sampleRates, float maxRate) {
        clearScreen();
        out.println();
        out.println(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        out.println(COLOR_CYAN + "  |" + COLOR_BOLD + COLOR_WHITE + "            SOUND CHECK - Select Sample Rate                " + COLOR_RESET + COLOR_CYAN + "|" + COLOR_RESET);
        out.println(COLOR_CYAN + "  +============================================================+" + COLOR_RESET);
        out.println();
        out.println(COLOR_BOLD + "  Device: " + COLOR_RESET + truncateString(deviceName, 50));
        out.println(COLOR_BOLD + "  Max supported rate: " + COLOR_RESET + formatSampleRate(maxRate));
        out.println();
        out.println(COLOR_BOLD + "  Available sample rates:" + COLOR_RESET);
        out.println();
        for (int i = 0; i < sampleRates.length; i++) {
            out.printf("    " + COLOR_GREEN + "[%d]" + COLOR_RESET + " %s%n", i + 1, formatSampleRate(sampleRates[i]));
        }
        out.println();
        out.println("    " + COLOR_GRAY + "[0] Back to device selection" + COLOR_RESET);
        out.println();
    }
    
    /**
     * Format sample rate for display (e.g., "48000 Hz" or "96 kHz")
     */
    private String formatSampleRate(float rate) {
        if (rate >= 1000) {
            if (rate % 1000 == 0) {
                return String.format("%.0f kHz", rate / 1000);
            } else {
                return String.format("%.1f kHz", rate / 1000);
            }
        } else {
            return String.format("%.0f Hz", rate);
        }
    }
    
    /**
     * Print error message
     */
    public void printError(String message) {
        out.println();
        out.println(COLOR_RED + "  [!] Error: " + COLOR_RESET + message);
        out.println();
    }
    
    /**
     * Print success message
     */
    public void printSuccess(String message) {
        out.println();
        out.println(COLOR_GREEN + "  [OK] " + COLOR_RESET + message);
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
        out.println(COLOR_CYAN + "  Thanks for using Sound Check!" + COLOR_RESET);
        out.println();
    }
}