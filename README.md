# Sound Check - Terminal Audio Level Meter

A simple Java application that displays dynamic audio level meters in the terminal. Designed to work on Raspberry Pi and other platforms using the standard Java Sound API.

## Features

- **Real-time audio level metering** with RMS and peak displays
- **Multi-channel support** - Automatically detects and displays separate meters for mono/stereo/multi-channel devices
- **Sample rate selection** - Choose from 5 sample rates scaled to your device's maximum capability
- **Device selection menu** - Choose from available audio input devices
- **Peak hold indicator** - Visual peak marker with decay
- **Clip detection** - Status indicators for signal levels ([OK], [HIGH], [CLIP])
- **Platform-independent** - Works on Raspberry Pi, macOS, Linux, Windows
- **ASCII display** - No emoji dependencies for maximum compatibility

## Requirements

- Java 11 or later
- Audio input device (microphone, USB audio interface, etc.)
- Terminal with UTF-8 support (for block characters)

## Building

```bash
cd soundcheck
mvn clean package
```

This will create `target/soundcheck-0.0.1-SNAPSHOT.jar`

## Running

### Using Maven:
```bash
mvn exec:java
```

### Using the JAR file:
```bash
java -jar target/soundcheck-0.0.1-SNAPSHOT.jar
```

## Usage

1. **Select Audio Device**: Choose from the list of available audio input devices
2. **Select Sample Rate**: Choose from 5 sample rates based on your device's maximum capability
3. **View Level Meters**: The display will update in real-time showing levels for each channel
4. **Test Your Audio**: Tap or speak into your microphone to see the levels change
5. **Exit**: Press `Ctrl+C` to exit

## Display Example

### Device Selection
```
  +============================================================+
  |         SOUND CHECK - Select Audio Input Device            |
  +============================================================+

  Available input devices:

    [1] USB Audio Device
    [2] Built-in Microphone
    [3] RODE VideoMic GO

    [0] Exit

  Enter device number (1-3):
```

### Sample Rate Selection
```
  +============================================================+
  |            SOUND CHECK - Select Sample Rate                |
  +============================================================+

  Device: USB Audio Device
  Max supported rate: 192 kHz

  Available sample rates:

    [1] 12 kHz
    [2] 24 kHz
    [3] 48 kHz
    [4] 96 kHz
    [5] 192 kHz

    [0] Back to device selection

  Enter sample rate option (1-5):
```

### Level Meters (Stereo)
```
  +============================================================+
  |              SOUND CHECK - Audio Level Meter               |
  +============================================================+

  Device: USB Audio Device
  Channels: 2 (Stereo)

  +-- Ch L ----------------------------------------------------------+
  | [ OK ] [████████████████████░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░] |
  |       -60       -40       -20      -10    -6  -3  0  dB        |
  |       RMS:   -18.3 dB    Peak:   -12.7 dB                      |
  +------------------------------------------------------------------+
  +-- Ch R ----------------------------------------------------------+
  | [ OK ] [█████████████████░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░░] |
  |       -60       -40       -20      -10    -6  -3  0  dB        |
  |       RMS:   -20.1 dB    Peak:   -14.2 dB                      |
  +------------------------------------------------------------------+

  Tap your microphone to test levels

  Press Ctrl+C to exit
```

### Level Meters (Mono)
```
  +============================================================+
  |              SOUND CHECK - Audio Level Meter               |
  +============================================================+

  Device: Built-in Microphone
  Channels: 1 (Mono)

  +-- Ch M ----------------------------------------------------------+
  | [HIGH] [███████████████████████████████████|░░░░░░░░░░░░░░] |
  |       -60       -40       -20      -10    -6  -3  0  dB        |
  |       RMS:    -4.2 dB    Peak:    -2.8 dB                      |
  +------------------------------------------------------------------+

  Tap your microphone to test levels

  Press Ctrl+C to exit
```

### Level Meters (Clipping)
```
  +-- Ch L ----------------------------------------------------------+
  | [CLIP] [█████████████████████████████████████████████████|] |
  |       -60       -40       -20      -10    -6  -3  0  dB        |
  |       RMS:    -0.5 dB    Peak:     0.3 dB                      |
  +------------------------------------------------------------------+
```

## Status Indicators

| Status | Peak Level | Meaning |
|--------|-----------|---------|
| `[LOW ]` | < -20 dB | Signal is very low |
| `[ OK ]` | -20 to -6 dB | Good signal level |
| `[HIGH]` | -6 to -1 dB | Signal approaching clipping |
| `[CLIP]` | > -1 dB | Signal is clipping! |

## Level Meter Components

- **█ (solid blocks)** - Active signal level (RMS)
- **░ (light blocks)** - Unused portion of meter
- **| (vertical bar)** - Peak hold marker (decays over time)
- **dB Scale** - Shows -60 dB to 0 dB reference points

## Sample Rate Options

The application automatically detects your device's maximum sample rate and provides 5 options:

| Max Rate | Available Options |
|----------|-------------------|
| 384 kHz | 24, 48, 96, 192, 384 kHz |
| 192 kHz | 12, 24, 48, 96, 192 kHz |
| 96 kHz | 8, 16, 24, 48, 96 kHz |
| 48 kHz | 8, 16, 22.05, 44.1, 48 kHz |
| 44.1 kHz | 8, 11.025, 16, 22.05, 44.1 kHz |

## Raspberry Pi Notes

This application uses the standard Java Sound API and should work out of the box on Raspberry Pi with OpenJDK. 

### Prerequisites
```bash
# Install OpenJDK 11 or later
sudo apt update
sudo apt install openjdk-11-jdk

# Verify Java installation
java -version
```

### Check Available Audio Devices
```bash
# List audio capture devices
arecord -l

# Test audio recording
arecord -d 5 test.wav
aplay test.wav
```

### Running on Raspberry Pi
```bash
# Clone or copy the project
cd soundcheck

# Build (if Maven is installed)
mvn clean package

# Or copy the pre-built JAR and run
java -jar soundcheck-0.0.1-SNAPSHOT.jar
```

### Terminal Compatibility
- The application uses UTF-8 block characters (█, ░)
- Most modern terminals on Raspberry Pi OS support these characters
- If you see garbled characters, ensure your terminal is set to UTF-8:
  ```bash
  export LANG=en_US.UTF-8
  ```

## Troubleshooting

### No audio devices found
- Check that your microphone is connected
- On Linux/Raspberry Pi: `arecord -l`
- On macOS: System Preferences → Sound → Input
- On Windows: Sound Settings → Input devices

### Format not supported errors
- Try different sample rates - some devices don't support all rates
- The application will try multiple formats automatically
- Check device documentation for supported formats

### Display issues
- Ensure terminal supports UTF-8 encoding
- Try a different terminal emulator
- On Raspberry Pi, use the default terminal or `lxterminal`

## Technical Details

- **Audio Format**: 16-bit signed PCM (8-bit fallback)
- **Channels**: Automatically detected (1-8 channels supported)
- **Buffer Size**: 50ms for low-latency metering
- **Update Rate**: ~20 FPS (50ms refresh)
- **dB Range**: -60 dB to 0 dB (0 dB = full scale)
- **Peak Hold**: 1.5 second hold with decay

## Project Structure

```
soundcheck/
├── pom.xml                           # Maven build configuration
├── README.md                         # This file
└── src/main/java/
    ├── mainapp/
    │   └── SoundCheck.java          # Main application entry point
    └── soundcheck/main/
        ├── AudioDeviceManager.java   # Device enumeration & format handling
        ├── LevelMeter.java           # Audio capture & level calculation
        └── TerminalDisplay.java      # Terminal rendering with ANSI codes

```

## License

Open source - feel free to modify and distribute.

## Contributing

This is a simple educational project. Feel free to fork and enhance!

Possible enhancements:
- Color support for terminals that support ANSI colors
- VU meter ballistics options (fast/slow)
- Audio file recording
- Network streaming of level data
- Configuration file for default settings

---

**Note**: This application is designed for audio level monitoring and testing. It is not a professional audio metering tool and should not be used for broadcast or mastering work where precision metering is required.
