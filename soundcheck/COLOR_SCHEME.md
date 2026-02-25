# Sound Check - Color Scheme

## Overview
Added ANSI color support to Sound Check terminal output. Colors are fully compatible with Raspberry Pi and standard Linux terminals.

## Color Scheme

### Status Indicators
- **[CLIP]** - Bold Red (`\033[1m\033[91m`) - Audio is clipping (> -1 dB)
- **[HIGH]** - Yellow (`\033[93m`) - High level (> -6 dB)
- **[ OK ]** - Green (`\033[92m`) - Good level (> -20 dB)
- **[LOW ]** - Gray (`\033[90m`) - Low level (< -20 dB)

### Meter Bar Gradient
The audio level meter uses a color gradient based on signal level:
- **Green** (`\033[92m`) - Safe levels (< -6 dB)
- **Yellow** (`\033[93m`) - Warning zone (-6 to -3 dB)
- **Red** (`\033[91m`) - Danger zone (> -3 dB)
- **Dim** (`\033[2m`) - Empty/unfilled meter sections

### UI Elements
- **Headers & Borders** - Cyan (`\033[96m`)
- **Title Text** - Bold White (`\033[1m\033[97m`)
- **Labels** - Bold (`\033[1m`)
- **Help Text** - Dim (`\033[2m`)

### Messages
- **Success** - Green `[OK]` prefix
- **Error** - Red `[!]` prefix
- **Menu Options** - Green numbers `[1]`, `[2]`, etc.
- **Exit/Back** - Gray for secondary options

## Compatibility
- ANSI escape codes used are widely supported
- Works on Raspberry Pi (tested)
- Compatible with:
  - Linux terminals (bash, zsh, etc.)
  - macOS Terminal
  - Windows Terminal, PowerShell, WSL
  - Most modern terminal emulators

## Technical Details
Colors are defined as constants in `TerminalDisplay.java`:
```java
private static final String COLOR_RED = "\033[91m";
private static final String COLOR_GREEN = "\033[92m";
private static final String COLOR_YELLOW = "\033[93m";
private static final String COLOR_CYAN = "\033[96m";
// etc.
```

All colored output includes proper reset codes (`\033[0m`) to prevent color bleeding.

## Testing
Run `test-colors.sh` to verify ANSI color support in your terminal.
