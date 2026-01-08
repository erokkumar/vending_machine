# Vending Machine - Quick Start Guide

## 🚀 How to Run

### Option 1: Double-click (Easiest)
```
run-gui.bat
```
Just double-click `run-gui.bat` and GUI will open!

### Option 2: Maven
```bash
mvnw.cmd clean compile
java -cp "target\classes;%USERPROFILE%\.m2\repository\com\jcraft\jsch\0.1.55\jsch-0.1.55.jar" com.example.vendingmm.VendingmmApplication
```

### Option 3: IDE
Run `VendingmmApplication.java` main method directly from your IDE.

## 📁 Project Structure

```
vendingmm/
├── src/main/java/com/example/vendingmm/
│   ├── VendingmmApplication.java    ← Main entry point (launches GUI)
│   ├── gui/
│   │   └── VendingGUI.java          ← Swing GUI for dispensing
│   ├── controller/
│   │   └── VendingController.java   ← REST API
│   └── service/
│       ├── SerialService.java       ← VMC communication service
│       └── AutoVender.java          ← Serial protocol handler
├── run-gui.bat                       ← Quick launcher
└── pom.xml                          ← Maven dependencies
```

## 🎯 Usage

1. **Run locally**: `run-gui.bat` → Opens GUI for controlling Pi
2. **Deploy to Pi**: Build JAR and run with `--server` flag

## 🔧 Pi Deployment

```bash
# Build
mvnw.cmd clean package

# Copy to Pi
scp target/vendingmm-0.0.1-SNAPSHOT.jar pi@192.168.1.40:~/vendingmm.jar

# Run on Pi
ssh pi@192.168.1.40
nohup java -jar vendingmm.jar --server --vending.serial.port=/dev/ttyUSB0 > vending.log 2>&1 &
```

## ✅ Features

- **GUI Control**: User-friendly interface for dispensing
- **Real-time Logs**: Live log viewing from Pi
- **SSH Connection**: Automatic connection to Pi (192.168.1.40)
- **REST API**: `/api/v1/vend/{coil}/{amount}`
