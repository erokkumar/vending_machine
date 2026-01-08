# Vending Machine Controller

A production-ready Java Spring Boot application for controlling vending machines via serial communication (MDB protocol).

## 🚀 Quick Start

### Option 1: GUI Mode (Local Control via Pi)
```bash
# Double-click or run:
run-gui.bat

# Or manually:
java -jar target\vendingmm-0.0.1-SNAPSHOT.jar
```
Opens GUI that connects to Raspberry Pi (192.168.1.40) via SSH and controls the vending machine remotely.

### Option 2: Server Mode (Direct Control)
```bash
# Build JAR
mvn clean package -DskipTests

# Run server
java -jar target\vendingmm-0.0.1-SNAPSHOT.jar --server
```
Starts REST API server on port 8080 for direct machine control.

---

## 📁 Project Structure

```
vendingmm/
├── src/main/java/com/example/vendingmm/
│   ├── VendingmmApplication.java    ← Main entry point
│   ├── controller/
│   │   └── VendingController.java   ← REST API with validation
│   ├── service/
│   │   ├── SerialService.java       ← Service layer with logging
│   │   └── AutoVender.java          ← MDB protocol handler
│   └── gui/
│       └── VendingGUI.java          ← Swing GUI for Pi control
├── src/main/resources/
│   └── application.properties       ← Configuration
├── run-gui.bat                       ← Quick launcher
└── pom.xml                          ← Dependencies
```

---

## 🎯 API Endpoints

### Vend Product
```http
GET /api/v1/vend/{selection}/{amount}
```

**Parameters:**
- `selection` (int): Coil number (0-999)
- `amount` (int): Amount in paise (e.g., 500 for Rs 5.00)

**Example:**
```bash
curl http://localhost:8080/api/v1/vend/55/500
```

**Response:**
```
Vend Completed
```

### Health Check
```http
GET /api/v1/health
```

**Response:**
```json
{
  "status": "UP",
  "service": "Vending Machine Controller",
  "serialConnected": true
}
```

---

## 🔧 Raspberry Pi Deployment

### 1. Build JAR
```bash
mvn clean package -DskipTests
```

### 2. Copy to Pi
```bash
scp target/vendingmm-0.0.1-SNAPSHOT.jar pi@192.168.1.40:~/vendingmm.jar
```

### 3. Run on Pi
```bash
# SSH to Pi
ssh pi@192.168.1.40

# Start server in background
nohup java -jar vendingmm.jar --server --vending.serial.port=/dev/ttyUSB0 > vending.log 2>&1 &

# Check if running
ps aux | grep java

# View logs
tail -f vending.log
```

### 4. Test Connection
```bash
# From Pi or remote machine
curl http://192.168.1.40:8080/api/v1/health
```

---

## ⚙️ Configuration

Edit `src/main/resources/application.properties`:

```properties
# Server port
server.port=8080

# Serial port (change based on your setup)
vending.serial.port=COM5              # Windows
# vending.serial.port=/dev/ttyUSB0    # Raspberry Pi

# Logging level
logging.level.com.example.vendingmm=DEBUG
```

**Override at runtime:**
```bash
java -jar vendingmm.jar --server --vending.serial.port=/dev/ttyUSB0
```

---

## 🐛 Troubleshooting

### Issue: "Serial port not connected"

**Check COM port:**
```powershell
# Windows
Get-WmiObject Win32_SerialPort | Select-Object DeviceID, Description
```

```bash
# Linux/Pi
ls -l /dev/ttyUSB* /dev/ttyS*
```

**Fix:** Update `application.properties` with correct port.

### Issue: GUI can't connect to Pi

**Checklist:**
1. ✅ Pi is on same network
2. ✅ Pi IP is 192.168.1.40 (or update in `VendingGUI.java`)
3. ✅ SSH is enabled on Pi
4. ✅ Password is correct (default: "bff")
5. ✅ Server is running on Pi

**Test SSH:**
```bash
ssh pi@192.168.1.40
```

### Issue: Product not dispensing

**Debug steps:**
1. Check health endpoint: `http://localhost:8080/api/v1/health`
2. Verify `serialConnected: true`
3. Check logs for errors
4. Test serial cable connection
5. Verify VMC is powered on

---

## ✅ Features

- ✨ **Dual Mode**: GUI for remote control + Server for direct API access
- 🔒 **Input Validation**: Prevents invalid selection/amount values
- 📊 **Comprehensive Logging**: SLF4J with DEBUG level for troubleshooting
- 🏥 **Health Check**: Monitor connection status
- 🔄 **Auto Retry**: Up to 3 attempts for failed vends
- 🛡️ **Error Handling**: Graceful failure with detailed error messages
- 📡 **MDB Protocol**: Full implementation with jam detection & recovery

---

## 📝 Development

### Build
```bash
mvn clean compile
```

### Run Tests
```bash
mvn test
```

### Package
```bash
mvn clean package
```

---

## 🔐 Security Note

⚠️ **Important**: GUI contains hardcoded Pi credentials. For production:
1. Move credentials to external config file
2. Use SSH key authentication
3. Don't commit credentials to Git

---

## 📄 License

MIT License - See LICENSE file for details

---

## 🤝 Support

For issues or questions, check the logs:
- **Windows**: Console output
- **Pi**: `tail -f vending.log`

**Common Log Messages:**
- ✅ `Serial port opened successfully` - Connection OK
- ❌ `Failed to open serial port` - Check COM port
- 📥 `VMC Response` - Communication with machine
- 🎉 `Vend process complete` - Success!

