# 🎤 Sound Check - Terminal Audio Level Meter

A simple Java application that displays dynamic audio level meters in the terminal. Designed to work on Raspberry Pi and other platforms using the standard Java Sound API.

## Features

- 🎵 Real-time audio level metering with RMS and peak displays
- 🎤 Device selection menu to choose from available audio inputs
- 📊 Visual level bars with emoji indicators
- 🔥 Peak hold and clipping detection
- 💻 Platform-independent (works on Raspberry Pi, macOS, Linux, Windows)

## Requirements

- Java 11 or later
- Audio input device (microphone, USB audio interface, etc.)

## Building

```bash
cd soundcheck
mvn clean package
```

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

1. When the application starts, you'll see a list of available audio input devices
2. Enter the number corresponding to your desired input device
3. The level meter will display in real-time
4. Tap or speak into your microphone to see the levels change
5. Press `Ctrl+C` to exit

## Display Legend

| Emoji | Meaning |
|-------|---------|
| 🟢 | Low level (safe) |
| 🟡 | Medium level |
| 🟠 | High level (approaching clip) |
| 🔴 | Clipping! |
| ✅ | Good level |
| ⚠️ | Warning - level too high |
| 🔥 | Clipping detected |

## Raspberry Pi Notes

This application uses the standard Java Sound API and should work out of the box on Raspberry Pi with OpenJDK. Make sure your audio input device is properly connected and recognized by ALSA.

To check available audio devices on Raspberry Pi:
```bash
arecord -l
```

## License

Open source - feel free to modify and distribute.
