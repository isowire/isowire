# IsoWire - ISO8583 Framework

A comprehensive ISO8583 library for building financial transaction systems. IsoWire provides robust message processing, flexible configuration, and server/client components for payment gateway development.

## Overview

IsoWire is a lightweight, modern ISO8583 framework designed for financial applications requiring payment message processing. It simplifies the development of ATM, POS, and banking gateway systems by providing a clean, extensible architecture with YAML-based configuration.

 **Dynamic Bitmap Support**: The packager writes 8 or 16 byte bitmaps automatically depending on field presence; secondary-bitmap indicator is set before packing.

## Architecture

IsoWire follows a clean, modular architecture for financial transaction processing:

### Core Components

- **ISOMessage**: ISO8583 message implementation with pack/unpack functionality and response generation helpers
- **BaseISOChannel**: Base communication channel with protocol implementations
- **ISOServer**: Server with virtual thread-per-task model and robust error handling
- **ISOFieldConfig**: YAML-driven field configuration with validation, formatting, and flexible loader support

### Channel Implementations

- **ASCII4ISOChannel**: ASCII-based ISO8583 communication (4-byte ASCII length header)
- **Binary2ISOChannel**: Binary protocol support (2-byte big-endian binary length header)
- **TCPTransportChannel**: Raw TCP socket communication with message length encoding

### Field Configuration

Field definitions are configured in `src/main/resources/iso8583-fields.yaml` (or custom YAML files):

```yaml
fields:
  - id: 2
    name: "PAN"
    type: "com.isowire.iso.LLCHAR"
    length: 99
    description: "Primary Account Number"
```

**Variable Length Fields:**
- LVAR (`com.isowire.iso.LCHAR`): 1-digit length indicator (max 9 characters)
- LLVAR (`com.isowire.iso.LLCHAR`): 2-digit length indicator (max 99 characters)
- LLLVAR (`com.isowire.iso.LLLCHAR`): 3-digit length indicator (max 999 characters)
- LLLLLVAR (`com.isowire.iso.LLLLLCHAR`): 5-digit length indicator (max 99,999 characters)

**Implicit Padding Rules:**
- **Numeric fields** (NUMERIC, AMOUNT): Left-padded with zeros
- **Signed Amount fields** (SIGNED_AMOUNT): Sign prefix ('D'/'C') + left-zero padded cents
- **Alphanumeric fields** (CHAR): Right-padded with spaces
- **Variable fields** (LCHAR, LLCHAR, LLLCHAR, LLLLLCHAR): No padding (length prefix only)

## Quick Start

### Prerequisites

- Java 21 (Java 21 LTS or GraalVM recommended)
- Maven wrapper included (no Maven installation required)
- OR Maven 3.9+ (if using Maven directly)

### Building

**Using Maven Wrapper (Recommended):**
```bash
# Compile the project
./mvnw clean compile

# Package as JAR
./mvnw clean package
```

**Using Shell Scripts:**
```bash
# Compile the project
./compile.sh
```

**Using Maven (if installed):**
```bash
mvn clean compile
mvn clean package
```

### Running the Server

```bash
# Start server on default port 9999
./start-server.sh

# Start server on custom port
./start-server.sh 8888

# Start server with custom port, threads, and channel (ASCII4 or BINARY2)
./start-server.sh 8888 20 ASCII4
```

### Running the Test Client

```bash
# Test against localhost:9999
./run-test-client.sh

# Test against specific host:port with channel
./run-test-client.sh localhost 8888 ASCII4
```

## Usage Examples

### Creating a Payment Server

```java
import com.isowire.iso.ISOMessage;
import com.isowire.iso.ISOServer;
import com.isowire.iso.ISORequestListener;
import com.isowire.iso.channel.ASCII4ISOChannel;
import com.isowire.iso.channel.TCPTransportChannel;
import com.isowire.iso.packager.ISODefaultPackager;
import com.isowire.iso.packager.ISOException;
import com.isowire.iso.packager.ISOPackagerParseException;
import com.isowire.iso.packager.ISOMessageProcessException;

import java.io.IOException;

public class PaymentServer {
    public static void main(String[] args) throws IOException {
        ISOServer server = new ISOServer(9999, () -> new ASCII4ISOChannel(new ISODefaultPackager(), new TCPTransportChannel()));
        server.setRequestListener(new PaymentRequestListener());
        server.start();
    }
}

class PaymentRequestListener implements ISORequestListener {
    @Override
    public ISOMessage processRequest(ISOMessage request) {
        // Create response with cloned fields and converted response MTI (e.g. 0100 -> 0110)
        ISOMessage response = request.createResponse();

        // Or copy only specific fields from request:
        // ISOMessage response = request.createResponse(2, 3, 4, 11, 41);

        // Add response code
        response.set(39, "00"); // Approved

        return response;
    }

    @Override
    public ISOMessage processError(String clientAddress, ISOException cause) {
        if (cause instanceof ISOPackagerParseException parseException) {
            // Access partially-parsed message and raw bytes if available
            ISOMessage partial = parseException.getPartialMessage();
            byte[] rawBytes = parseException.getRawData();
        } else if (cause instanceof ISOMessageProcessException processException) {
            // Access request message that failed during processing
            ISOMessage failedMsg = processException.getISOMessage();
        }
        return null; // Return error ISOMessage or null to close channel
    }
}
```

### Creating a Payment Client

```java
import com.isowire.iso.ISOMessage;
import com.isowire.iso.channel.ASCII4ISOChannel;
import com.isowire.iso.channel.TCPTransportChannel;
import com.isowire.iso.packager.ISODefaultPackager;
import com.isowire.iso.packager.ISOException;

public class PaymentClient {
    public static void main(String[] args) throws ISOException {
        ASCII4ISOChannel channel = new ASCII4ISOChannel(new ISODefaultPackager(), new TCPTransportChannel("localhost", 9999));
        channel.connect();

        // Create financial transaction request
        ISOMessage request = createPaymentRequest(
                "1234567890123456",  // PAN
                "000000001000",      // Amount
                "TERM001"            // Terminal ID
        );

        // Send and receive response
        ISOMessage response = channel.sendAndWait(request, 30000);

        System.out.println("Response Code: " + response.get(39));
        System.out.println("Populated Fields: " + response.getFieldSet());

        channel.disconnect();
    }

    private static ISOMessage createPaymentRequest(String pan, String amount, String terminalId) {
        ISOMessage msg = new ISOMessage();
        msg.setMTI("0100");  // Authorization request
        msg.set(2, pan);
        msg.set(4, amount);
        msg.set(11, "000001");
        msg.set(41, terminalId);
        return msg;
    }
}
```

## Field Types

### Supported Field Types

- **NUMERIC** (`com.isowire.iso.NUMERIC`): Fixed-length numeric fields (auto left-zero padded)
- **CHAR** (`com.isowire.iso.CHAR`): Fixed-length alphanumeric fields (auto right-space padded)
- **LCHAR** (`com.isowire.iso.LCHAR`): Variable-length alphanumeric fields with 1-digit length indicator (max 9 characters)
- **LLCHAR** (`com.isowire.iso.LLCHAR`): Variable-length alphanumeric fields with 2-digit length indicator (max 99 characters)
- **LLLCHAR** (`com.isowire.iso.LLLCHAR`): Variable-length alphanumeric fields with 3-digit length indicator (max 999 characters)
- **LLLLLCHAR** (`com.isowire.iso.LLLLLCHAR`): Variable-length alphanumeric fields with 5-digit length indicator (max 99,999 characters)
- **AMOUNT** (`com.isowire.iso.AMOUNT`): Fixed-length amount fields (typically 12 digits, auto left-zero padded)
- **SIGNED_AMOUNT** (`com.isowire.iso.SIGNED_AMOUNT`): Fixed-length signed amount with sign indicator ('D'/'C') and 2 decimal places (e.g., `D10.50` serialized as sign + zero-padded cents)
- **ASCII_BITMAP** (`com.isowire.iso.ASCII_BITMAP`): ASCII-formatted bitmap handling (automatic)
- **BITMAP** (`com.isowire.iso.BITMAP`): Binary bitmap packager (8 or 16 bytes binary)

Note: Subfields are supported via the `subFields` configuration. Subfields are represented as nested ISOFieldConfig entries and use the same packager classes (e.g., NUMERIC, CHAR, LLCHAR). For custom encodings, implement an ISOFieldPackager and set the field's `type` to the packager's fully-qualified class name.

### Automatic Padding

The framework applies ISO8583 standard padding automatically - no manual configuration needed:

**Numeric Fields (NUMERIC, AMOUNT):**
```java
msg.set(4, "1000");    // Amount field (length 12)
// On wire: "000000001000" (left-padded with zeros)
```

**Signed Amount Fields (SIGNED_AMOUNT):**
```java
msg.set(4, "D10.50");  // Signed amount field (length 12)
// On wire: "D00000001050" (sign + 11-digit zero-padded cents)
```

**Alphanumeric Fields (CHAR):**
```java
msg.set(41, "TERM01");  // Terminal ID (length 8)  
// On wire: "TERM01  " (right-padded with spaces)
```

**Variable Fields (LCHAR, LLCHAR, LLLCHAR, LLLLLCHAR):**
```java
msg.set(2, "1234567890123456"); // PAN (LLCHAR, max 99)
// On wire: "161234567890123456" (2-digit length + data, no padding)
```

**Dynamic Length Validation:**
The packager automatically calculates maximum length based on length indicator:
- LVAR (1 digit) → max 9 characters
- LLVAR (2 digits) → max 99 characters
- LLLVAR (3 digits) → max 999 characters
- LLLLLVAR (5 digits) → max 99,999 characters

### Configuration Loader

Field configurations can be loaded from multiple sources using `ISOFieldConfig.Loader`:

```java
// 1. Default: Load iso8583-fields.yaml from classpath
Map<Integer, ISOFieldConfig> configs = ISOFieldConfig.Loader.load();

// 2. Custom resource: Load named YAML file from classpath
Map<Integer, ISOFieldConfig> configs = ISOFieldConfig.Loader.load("custom-iso8583-fields.yaml");

// 3. External file: Load YAML configuration from absolute or relative filesystem path
Map<Integer, ISOFieldConfig> configs = ISOFieldConfig.Loader.loadFromFile("/etc/isowire/fields.yaml");

// Pass loaded configuration to packager
ISODefaultPackager packager = new ISODefaultPackager(configs);
```

## Message Handling & Response Creation

`ISOMessage` (extending `ISODataElement`) provides built-in utilities for inspecting and responding to messages:

```java
// Create a full cloned response message with automatic MTI conversion (e.g. 0100 -> 0110, 0200 -> 0210)
ISOMessage response = request.createResponse();

// Create a new response message copying ONLY specific field numbers:
ISOMessage selectiveResponse = request.createResponse(2, 3, 4, 11, 41);

// Inspect present field numbers as a Set or primitive array:
Set<Integer> fieldSet = request.getFieldSet(); // e.g. [2, 3, 4, 11, 41]
int[] fieldNumbers = request.getFieldNumbers();
```

## Error Handling & Exceptions

`ISOServer` automatically catches parse and processing exceptions and delegates to `ISORequestListener.processError`:

```java
public class CustomRequestListener implements ISORequestListener {
    @Override
    public ISOMessage processRequest(ISOMessage request) {
        // Business processing logic
        return request.createResponse(2, 4, 11);
    }

    @Override
    public ISOMessage processError(String clientAddress, ISOException cause) {
        if (cause instanceof ISOPackagerParseException parseEx) {
            // Raw bytes or partially-unpacked message available for diagnostics/logging
            byte[] raw = parseEx.getRawData();
            ISOMessage partial = parseEx.getPartialMessage();
            logger.error("Parse error from {}: raw bytes length={}", clientAddress, raw != null ? raw.length : 0);
        } else if (cause instanceof ISOMessageProcessException procEx) {
            // Incoming message available that caused an unhandled error
            ISOMessage failedMsg = procEx.getISOMessage();
            logger.error("Processing failed for MTI={}", failedMsg.getMTI(), procEx.getCause());
        }

        // Return an ISOMessage error response to send back to the client, or null to close connection
        return null;
    }
}
```

### Exception Hierarchy

- **`ISOException`**: Base exception class for framework errors.
- **`ISOPackagerParseException`**: Thrown when message unpacking/packing fails (e.g. buffer overrun, unparsed trailing bytes, invalid field encoding). Provides `getPartialMessage()` and `getRawData()`.
- **`ISOMessageProcessException`**: Thrown during request handling failure. Provides `getISOMessage()` representing the request that failed.

## Message Format

IsoWire uses standard ISO8583 message format:

```
[Length Header: 4 bytes][MTI: 4 bytes][Bitmap: 8/16 bytes][Data Fields]
```

**Example message structure:**
1. **Length Header**: 4 bytes ASCII (big-endian) indicating message length
2. **MTI**: 4 bytes ASCII (e.g., "0100" for authorization request)
3. **Bitmap**: 8 or 16 bytes indicating which fields are present
4. **Data Fields**: Variable-length fields based on bitmap

## Customization

### Adding Custom Field Types

```java
public class EPOCH extends NUMERIC {
    @Override
    public String pack(DataOutputStream dos, ISOFieldConfig config, String value) 
            throws IOException, ISOException {
        // Convert timestamp to epoch seconds
        long epoch = System.currentTimeMillis() / 1000;
        return super.pack(dos, config, String.valueOf(epoch));
    }
}
```

### Creating Custom Channels

```java
public class SSLChannel extends BaseISOChannel {
    private SSLContext sslContext;
    
    @Override
    public void connect() throws ISOException {
        // Implement SSL/TLS connection
        SSLSocketFactory factory = sslContext.getSocketFactory();
        SSLSocket socket = (SSLSocket) factory.createSocket(host, port);
        // Configure socket and set in channel
    }
}
```

### Extended Configuration

Add subfields to `iso8583-fields.yaml`:

```yaml
- id: 60
  name: "Reserved Private"
  type: "com.isowire.iso.LLLCHAR"
  length: 999
  description: "Reserved - Private Use"
  subFields:
    - id: 1
      name: "Auth Type"
      type: "com.isowire.iso.CHAR"
      length: 2
      description: "Authentication type indicator"
```


## Building

**Using Maven Wrapper (Recommended):**
```bash
# Compile the project
./mvnw clean compile

# Package as JAR
./mvnw clean package
```

**Using Shell Scripts:**
```bash
# Compile the project
./compile.sh
```

**Using Maven (if installed):**
```bash
mvn clean compile
mvn clean package
```

## Integration

### Maven Dependency

```xml
<dependency>
    <groupId>com.isowire</groupId>
    <artifactId>isowire</artifactId>
    <version>1.0.0</version>
</dependency>
```

### Spring Boot Integration

```java
@Configuration
public class IsoWireConfig {

    @Bean
    public ISOServer isoServer(ISORequestListener requestListener) {
        ISOServer server = new ISOServer(9999, channelSupplier("ASCII4"));
        server.setRequestListener(requestListener);
        return server;
    }

    @Bean
    public Supplier<ISOServerChannel> channelSupplier(String channelType) {
        return () -> {
            BaseISOChannel channel = switch (channelType) {
                case "BINARY2" -> new Binary2ISOChannel(new ISODefaultPackager(), new TCPTransportChannel());
                default        -> new ASCII4ISOChannel(new ISODefaultPackager(), new TCPTransportChannel());
            };

            channel.setHeader("6000000000");
            return channel;
        };
    }

    @Bean
    public SmartLifecycle isoServerLifecycle(ISOServer server) {
        return new SmartLifecycle() {

            @Override
            public void start() {
                Thread.ofVirtual()
                        .name("isowire-server")
                        .start(() -> {
                            try {
                                server.start();
                            } catch (IOException e) {
                                throw new UncheckedIOException(e);
                            }
                        });
            }

            @Override
            public void stop() {
                server.stop();
            }

            @Override
            public boolean isRunning() {
                return server.isRunning();
            }

            @Override
            public boolean isAutoStartup() {
                return true;
            }
        };
    }
}
```


## Logging

IsoWire uses SLF4J with Logback for flexible logging:

- **Console**: Real-time logging during development
- **File**: `logs/isowire-server.log` with automatic rotation
- **Configurable**: Log levels and formats in `logback.xml`

## Performance

- **Virtual Threads**: Java 21 virtual threads for highly concurrent request handling
- **Efficient I/O**: Non-blocking message processing with TCP transport channels
- **Dynamic Validation**: Runtime length validation without hardcoded checks
- **Modern Architecture**: Records for immutable configuration, pattern matching for clean code

## Use Cases

IsoWire is ideal for:
- **Payment Gateways**: Process authorization and settlement messages
- **ATM Systems**: Handle cash withdrawal and balance inquiries
- **POS Terminals**: Manage card-present transactions
- **Banking Interfaces**: Connect to switches and networks
- **Testing Tools**: ISO8583 message simulation and testing

## Support

For detailed usage examples and Maven commands, see:
- `QUICKSTART.md` - Quick start guide
- `MAVEN_COMMANDS.md` - Maven build commands

## License

This project is provided as-is for financial application development.

## Contributing

IsoWire is designed for extensibility. Common customizations include:
- Additional field packagers for specific network requirements
- Custom channel implementations for secure communication
- Extended validation rules for compliance
- Integration with specific payment network protocols
