package mainapp;

import soundcheck.main.AudioDeviceManager;
import soundcheck.main.LevelMeter;
import soundcheck.main.TerminalDisplay;

import javax.sound.sampled.*;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.List;

/**
 * 🎤 Sound Check - Terminal Audio Level Meter
 * 
 * A simple Java application that displays dynamic audio level meters
 * in the terminal. Designed to work on Raspberry Pi and other platforms.
 * 
 * @author SoundCheck
 */
public class SoundCheck {
    
    private AudioDeviceManager deviceManager;
    private TerminalDisplay display;
    private LevelMeter levelMeter;
    private volatile boolean running;
    
    public SoundCheck() {
        deviceManager = new AudioDeviceManager();
        display = new TerminalDisplay(System.out);
        running = true;
    }
    
    /**
     * Main entry point
     */
    public static void main(String[] args) {
        SoundCheck soundCheck = new SoundCheck();
        soundCheck.run();
    }
    
    /**
     * Run the application
     */
    public void run() {
        // Set up shutdown hook for cleanup
        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            cleanup();
        }));
        
        try {
            while (running) {
                // Select device
                int deviceIndex = selectDevice();
                if (deviceIndex < 0) {
                    display.printGoodbye();
                    return;
                }
                
                // Select sample rate
                float sampleRate = selectSampleRate(deviceIndex);
                if (sampleRate < 0) {
                    // User chose to go back, continue to device selection
                    continue;
                }
                
                // Start level metering
                startMetering(deviceIndex, sampleRate);
                break;
            }
            
        } catch (Exception e) {
            display.printError("Fatal error: " + e.getMessage());
            e.printStackTrace();
        } finally {
            cleanup();
        }
    }
    
    /**
     * Display device selection menu and get user choice
     */
    private int selectDevice() {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        
        while (true) {
            List<String> devices = deviceManager.getDeviceNames();
            display.printDeviceMenu(devices);
            
            if (devices.isEmpty()) {
                return -1;
            }
            
            System.out.print("  Enter device number (1-" + devices.size() + "): ");
            
            try {
                String input = reader.readLine();
                if (input == null) {
                    return -1;
                }
                input = input.trim();
                
                int choice = Integer.parseInt(input);
                
                if (choice == 0) {
                    return -1; // Exit
                }
                
                if (choice >= 1 && choice <= devices.size()) {
                    return choice - 1; // Convert to 0-based index
                }
                
                display.printError("Invalid choice. Please enter a number between 1 and " + devices.size());
                
            } catch (NumberFormatException e) {
                display.printError("Please enter a valid number");
            } catch (IOException e) {
                display.printError("Error reading input: " + e.getMessage());
                return -1;
            }
        }
    }
    
    /**
     * Display sample rate selection menu and get user choice
     * Returns the selected sample rate, or -1 to go back
     */
    private float selectSampleRate(int deviceIndex) {
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in));
        String deviceName = deviceManager.getDeviceNames().get(deviceIndex);
        
        // Find max sample rate and generate options
        float maxRate = deviceManager.findMaxSampleRate(deviceIndex);
        float[] sampleRates = AudioDeviceManager.getSampleRateOptions(maxRate);
        
        while (true) {
            display.printSampleRateMenu(deviceName, sampleRates, maxRate);
            
            System.out.print("  Enter sample rate option (1-" + sampleRates.length + "): ");
            
            try {
                String input = reader.readLine();
                if (input == null) {
                    return -1;
                }
                input = input.trim();
                
                int choice = Integer.parseInt(input);
                
                if (choice == 0) {
                    return -1; // Go back to device selection
                }
                
                if (choice >= 1 && choice <= sampleRates.length) {
                    return sampleRates[choice - 1];
                }
                
                display.printError("Invalid choice. Please enter a number between 1 and " + sampleRates.length);
                
            } catch (NumberFormatException e) {
                display.printError("Please enter a valid number");
            } catch (IOException e) {
                display.printError("Error reading input: " + e.getMessage());
                return -1;
            }
        }
    }
    
    /**
     * Start the level metering display
     */
    private void startMetering(int deviceIndex, float sampleRate) throws LineUnavailableException {
        String deviceName = deviceManager.getDeviceNames().get(deviceIndex);
        display.setDeviceName(deviceName);
        
        // Create audio format with selected sample rate
        AudioFormat format = deviceManager.createFormat(deviceIndex, sampleRate);
        if (format == null) {
            // Fall back to finding any supported format
            format = deviceManager.findSupportedFormat(deviceIndex);
        }
        if (format == null) {
            // Fall back to default format
            format = AudioDeviceManager.getDefaultFormat();
        }
        
        display.printSuccess("Opening device: " + deviceName);
        System.out.println("  Audio format: " + format.getSampleRate() + " Hz, " + 
                          format.getSampleSizeInBits() + "-bit, " +
                          format.getChannels() + " channel(s)");
        
        try {
            Thread.sleep(1500); // Brief pause to show info
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        
        // Get the target data line
        TargetDataLine line = deviceManager.getTargetDataLine(deviceIndex, format);
        
        // Create and start level meter
        levelMeter = new LevelMeter(line, format);
        levelMeter.start();
        
        int numChannels = levelMeter.getNumChannels();
        display.setNumChannels(numChannels);
        
        // Clear screen and hide cursor for clean dynamic display
        display.clearScreen();
        display.hideCursor();
        
        // Prepare arrays for channel data
        double[] rmsLevels = new double[numChannels];
        double[] peakLevels = new double[numChannels];
        double[] peakHolds = new double[numChannels];
        
        // Main display loop - single renderFrame call handles everything
        while (running && levelMeter.isRunning()) {
            // Collect data for all channels
            for (int ch = 0; ch < numChannels; ch++) {
                rmsLevels[ch] = levelMeter.getRmsLevel(ch);
                peakLevels[ch] = levelMeter.getPeakLevel(ch);
                peakHolds[ch] = levelMeter.getPeakHold(ch);
            }
            
            display.renderFrame(rmsLevels, peakLevels, peakHolds);
            
            try {
                Thread.sleep(50); // ~20 FPS refresh rate
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }
    
    /**
     * Cleanup resources
     */
    private void cleanup() {
        running = false;
        display.showCursor();
        
        if (levelMeter != null) {
            levelMeter.stop();
        }
        
        display.printGoodbye();
    }
}
