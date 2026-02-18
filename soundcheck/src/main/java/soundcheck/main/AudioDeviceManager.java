package soundcheck.main;

import javax.sound.sampled.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Manages audio input devices using Java Sound API
 */
public class AudioDeviceManager {
    
    private List<Mixer.Info> inputDevices;
    
    public AudioDeviceManager() {
        inputDevices = new ArrayList<>();
        refreshDevices();
    }
    
    /**
     * Refresh the list of available input devices
     */
    public void refreshDevices() {
        inputDevices.clear();
        Mixer.Info[] mixers = AudioSystem.getMixerInfo();
        
        for (Mixer.Info mixerInfo : mixers) {
            Mixer mixer = AudioSystem.getMixer(mixerInfo);
            Line.Info[] targetLines = mixer.getTargetLineInfo();
            
            // Check if this mixer has target data lines (input capability)
            for (Line.Info lineInfo : targetLines) {
                if (lineInfo instanceof DataLine.Info) {
                    inputDevices.add(mixerInfo);
                    break;
                }
            }
        }
    }
    
    /**
     * Get list of input device names
     */
    public List<String> getDeviceNames() {
        List<String> names = new ArrayList<>();
        for (Mixer.Info info : inputDevices) {
            names.add(info.getName());
        }
        return names;
    }
    
    /**
     * Get number of available input devices
     */
    public int getDeviceCount() {
        return inputDevices.size();
    }
    
    /**
     * Get mixer info by index
     */
    public Mixer.Info getDevice(int index) {
        if (index >= 0 && index < inputDevices.size()) {
            return inputDevices.get(index);
        }
        return null;
    }
    
    /**
     * Get a TargetDataLine for the specified device
     */
    public TargetDataLine getTargetDataLine(int deviceIndex, AudioFormat format) throws LineUnavailableException {
        Mixer.Info mixerInfo = getDevice(deviceIndex);
        if (mixerInfo == null) {
            throw new LineUnavailableException("Invalid device index: " + deviceIndex);
        }
        
        Mixer mixer = AudioSystem.getMixer(mixerInfo);
        DataLine.Info dataLineInfo = new DataLine.Info(TargetDataLine.class, format);
        
        if (!mixer.isLineSupported(dataLineInfo)) {
            throw new LineUnavailableException("Format not supported by device: " + mixerInfo.getName());
        }
        
        return (TargetDataLine) mixer.getLine(dataLineInfo);
    }
    
    /**
     * Get a standard audio format for level metering
     */
    public static AudioFormat getDefaultFormat() {
        float sampleRate = 44100.0f;
        int sampleSizeInBits = 16;
        int channels = 2; // prefer stereo
        boolean signed = true;
        boolean bigEndian = false;
        return new AudioFormat(sampleRate, sampleSizeInBits, channels, signed, bigEndian);
    }
    
    /**
     * Try different audio formats to find one that works (prefer stereo)
     */
    public AudioFormat findSupportedFormat(int deviceIndex) {
        Mixer.Info mixerInfo = getDevice(deviceIndex);
        if (mixerInfo == null) return null;
        
        Mixer mixer = AudioSystem.getMixer(mixerInfo);
        
        // Try different formats - prefer stereo over mono
        float[] sampleRates = {44100.0f, 48000.0f, 22050.0f, 16000.0f, 8000.0f};
        int[] sampleSizes = {16, 8};
        int[] channelCounts = {2, 1}; // Try stereo first
        
        for (float rate : sampleRates) {
            for (int bits : sampleSizes) {
                for (int channels : channelCounts) {
                    AudioFormat format = new AudioFormat(rate, bits, channels, true, false);
                    DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);
                    if (mixer.isLineSupported(info)) {
                        return format;
                    }
                }
            }
        }
        return null;
    }
}
