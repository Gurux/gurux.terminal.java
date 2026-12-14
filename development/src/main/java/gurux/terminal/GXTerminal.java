// --------------------------------------------------------------------------
// Gurux Ltd
//
// Copyright (c) Gurux Ltd.
//
// This file is part of Gurux Device Framework.
//
// Commit: $Format:%H$
// Date:   $Format:%cI$
//
// This software is available under either of the following licenses:
//
// 1. GNU General Public License, version 2 only (GPL-2.0-only).
//    See the LICENSE file included with this distribution.
//
// 2. A commercial license granted by Gurux Ltd under a separate written
//    agreement. Use under this option requires a valid commercial license
//    and is governed by the terms of that agreement.
//
// If you have not obtained a commercial license from Gurux Ltd,
// use of this software is governed by GPL-2.0-only.
//
// Commercial licensing: https://www.gurux.fi/
//
// SPDX-License-Identifier: GPL-2.0-only OR LicenseRef-Gurux-Commercial
// --------------------------------------------------------------------------

package gurux.terminal;

import gurux.common.GXMediaBase;

import gurux.common.IGXAsyncMedia;

import java.util.concurrent.CompletableFuture;

import java.io.StringReader;
import java.io.UnsupportedEncodingException;

import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import gurux.common.GXCommon;
import gurux.common.GXSynchronousMediaBase;
import gurux.common.IGXMedia2;
import gurux.common.ReceiveEventArgs;
import gurux.common.ReceiveParameters;
import gurux.common.TraceEventArgs;
import gurux.common.enums.MediaState;
import gurux.common.enums.TraceLevel;
import gurux.common.enums.TraceTypes;
import gurux.io.BaudRate;
import gurux.io.Handshake;
import gurux.serial.GXSerial;
import gurux.io.Parity;
import gurux.io.StopBits;
import gurux.terminal.enums.AvailableMediaSettings;

/**
 * The GXTerminal component determines methods that make the communication
 * possible using terminal (modem) connection.
 */
public class GXTerminal extends GXMediaBase implements IGXMedia2 {
    /**
     * Error string.
     */
    static final String ERROR = "ERROR:";

    /**
     * Asynchronous reply timeout configured through the media contract.
     */
    private int asyncWaitTime;
    /**
     * Minimum reply size in bytes.
     */
    static final int MIN_REPLY_SIZE = 5;

    /**
     * How long is waited before AT command is sent after connection is made.
     */
    static final int INITIALIZE_SLEEP = 100;

    /**
     * Initialized connection wait time.
     */
    static final int INITIALIZE_CONNECTION_WAIT_TIME = 30000;

    /**
     * Initialized command wait time.
     */
    static final int INITIALIZE_COMMAND_WAIT_TIME = 3000;

    /**
     * Used PIN code.
     */
    private String pin;

    /**
     * Enumeration of progress.
     */
    enum Progress {
        /**
         * No progress.
         */
        NONE,

        /**
         * Connecting to the terminal.
         */
        CONNECTING,

        /**
         * Connected to the terminal.
         */
        CONNECTED
    }

    /**
     * How long connection can take.
     */
    private int connectionWaitTime = INITIALIZE_CONNECTION_WAIT_TIME;

    /**
     * How long command reply can take.
     */
    private int commadWaitTime = INITIALIZE_COMMAND_WAIT_TIME;

    /**
     * Progress status.
     */
    private Progress progress;
    /**
     * Is in server mode.
     */
    private boolean server;
    /**
     * Initialize commands for the modem..
     */
    private String[] initializeCommands;
    /**
     * Phone number to call.
     */
    private String phoneNumber;

    /** The modem owns framing and synchronous replies. */
    final ModemTransport transport = new ModemTransport();

    /** Passes raw serial input to the modem session. */
    final class ModemTransport extends GXSerial {
        @Override
        protected void onSerialData(final ReceiveBuffer buffer, final byte[] data) {
            GXTerminal.this.acceptInput(GXTerminal.this.syncBase, GXTerminal.this::getPortName, data);
        }

        @Override
        protected void onSerialError(final RuntimeException error) {
            GXTerminal.this.dispatchError(error);
        }
    }

    /**
     * Trace level.
     */
    private TraceLevel trace = TraceLevel.OFF;
    /**
     * End of packet.
     */
    private Object eop;
    /**
     * Configurable settings.
     */
    private int configurableSettings;

    /**
     * Constructor.
     */
    public GXTerminal() {
        phoneNumber = "";
        syncBase = new ReceiveBuffer(getReadBufferSize());
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
    }

    /**
     * Constructor.
     *
     * @param port
     *            Serial port.
     * @param baudRateValue
     *            Baud rate.
     * @param dataBitsValue
     *            Data bits.
     * @param parityValue
     *            Parity.
     * @param stopBitsValue
     *            Stop bits.
     */
    public GXTerminal(final String port, final BaudRate baudRateValue, final int dataBitsValue,
            final Parity parityValue, final StopBits stopBitsValue) {
        phoneNumber = "";
        syncBase = new ReceiveBuffer(getReadBufferSize());
        setConfigurableSettings(AvailableMediaSettings.ALL.getValue());
        setPortName(port);
        setBaudRate(baudRateValue);
        setDataBits(dataBitsValue);
        setParity(parityValue);
        setStopBits(stopBitsValue);
    }

    /**
     * Gets an array of serial port names for the current computer.
     *
     * @return Collection of available serial ports.
     */
    public static String[] getPortNames() {
        return GXSerial.getPortNames();
    }

    /**
     * Get baud rates supported by given serial port.
     *
     * @param portName
     *            Name of serial port.
     * @return Collection of available baud rates.
     */
    public static BaudRate[] getAvailableBaudRates(final String portName) {
        return new BaudRate[] { BaudRate.BAUD_RATE_300, BaudRate.BAUD_RATE_600, BaudRate.BAUD_RATE_1800,
                BaudRate.BAUD_RATE_2400, BaudRate.BAUD_RATE_4800, BaudRate.BAUD_RATE_9600, BaudRate.BAUD_RATE_19200,
                BaudRate.BAUD_RATE_38400 };
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final TraceLevel getTrace() {
        return trace;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setTrace(final TraceLevel value) {
        trace = value;
        syncBase.setTrace(value);
    }

    /**
     * Notify clients from error occurred.
     *
     * @param ex
     *            Occurred error.
     */
    final void notifyError(final RuntimeException ex) {
        dispatchError(ex);
    }

    /**
     * Notify clients from new data received.
     *
     * @param e
     *            Received event argument.
     */
    final void notifyReceived(final ReceiveEventArgs e) {
        dispatchReceived(e);
    }

    /**
     * Notify clients from trace events.
     *
     * @param e
     *            Trace event argument.
     */
    final void notifyTrace(final TraceEventArgs e) {
        dispatchTrace(e);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final int getConfigurableSettings() {
        return configurableSettings;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setConfigurableSettings(final int value) {
        this.configurableSettings = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean properties(final javax.swing.JFrame parent) {
        GXSettings dlg = new GXSettings(parent, true, this);
        dlg.pack();
        dlg.setVisible(true);
        return dlg.isAccepted();
    }

    /**
     * Displays the copyright of the control, user license, and version
     * information, in a dialog box.
     */
    public final void aboutBox() {
        throw new UnsupportedOperationException();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void send(final Object data, final String target) {
        sendUnchecked(() -> sendAsync(GXSynchronousMediaBase.getAsByteArray(data), target));
    }

    /**
     * Writes one payload on the owning transport worker.
     * @param data outgoing payload
     * @param target optional destination
     */
    private void sendTransport(final Object data, final String target) {
        if (!transport.isOpen()) {
            throw new IllegalStateException(GXMessages.get("MediaClosed"));
        }
        if (trace == TraceLevel.VERBOSE) {
            notifyTrace(new TraceEventArgs(TraceTypes.SENT, data));
        }
        // Reset last position if end of packets is used.
        synchronized (syncBase.getSync()) {
            syncBase.resetLastPosition();
        }
        byte[] buff = GXSynchronousMediaBase.getAsByteArray(data);
        if (buff == null) {
            throw new IllegalArgumentException(GXMessages.get("InvalidData"));
        }
        writeSerial(buff);
        addBytesSent(buff.length);
    }

    /**
     * Get error from the string.
     *
     * @param reply
     *            Reply string from the modem.
     * @return Error string if exists.
     */
    private static String getError(final String reply) {

        int pos = reply.indexOf(GXTerminal.ERROR);
        if (pos != -1) {
            return reply.substring(pos + GXTerminal.ERROR.length()).trim();
        }
        return reply.trim();
    }

    /**
     * Acquires the transport on the lifecycle worker and publishes readiness.
     * @throws Exception if configuration or connection acquisition fails
     */
    @Override
    protected final void openTransport() throws Exception {
        closeTransport();
        syncBase = new ReceiveBuffer(getReadBufferSize());
        syncBase.open();
        syncBase.setTrace(trace);
        try {
            if (getPortName() == null || getPortName().isEmpty()) {
                throw new IllegalArgumentException(GXMessages.get("PortNotSelected"));
            }
            synchronized (syncBase.getSync()) {
                syncBase.resetLastPosition();
            }
            notifyMediaStateChange(MediaState.OPENING);
            if (Thread.currentThread().isInterrupted()) {
                throw new InterruptedException();
            }
            if (trace.ordinal() >= TraceLevel.INFO.ordinal()) {
                String eopStr = "None";
                if (getEop() instanceof byte[]) {
                    eopStr = GXCommon.bytesToHex((byte[]) getEop());
                } else if (getEop() != null) {
                    eopStr = getEop().toString();
                }
                notifyTrace(new TraceEventArgs(TraceTypes.INFO,
                        "Settings: Port: " + this.getPortName() + " Baud Rate: " + getBaudRate() + " Data Bits: "
                                + getDataBits() + " Parity: " + getParity().toString() + " Stop Bits: "
                                + getStopBits().toString() + " Eop:" + eopStr));
            }
            transport.open();
            Thread.sleep(INITIALIZE_SLEEP);
            try {
                // Send AT
                try (IGXAsyncMedia.SynchronousScope scope = beginSynchronous()) {
                    if (getInitializeCommands() != null) {
                        for (String it : getInitializeCommands()) {
                            sendCommand(it + "\r\n", commadWaitTime, null, true);
                        }
                    }
                    // Send AT few times. This helps for several modems.
                    String reply;
                    sendCommand("AT\r", commadWaitTime, null, false);
                    sendCommand("AT\r", commadWaitTime, null, false);
                    if (server) {
                        if (!"OK".equalsIgnoreCase(sendCommand("AT\r", commadWaitTime, null, false))) {
                            reply = sendCommand("AT\r", commadWaitTime, null, true);
                            if (!"OK".equalsIgnoreCase(reply)) {
                                throw new Exception(GXMessages.get("InvalidReply"));
                            }
                        }
                        reply = sendCommand("ATA\r", commadWaitTime, null, true);
                        if (!"ATA".equalsIgnoreCase(reply)) {
                            throw new Exception(GXMessages.get("InvalidReply"));
                        }
                        progress = Progress.CONNECTING;
                    } else {
                        // Send AT
                        if ("OK".compareToIgnoreCase(sendCommand("AT\r", commadWaitTime, null, false)) != 0) {
                            reply = sendCommand("AT\r", commadWaitTime, null, true);
                            if ("OK".compareToIgnoreCase(reply) != 0) {
                                throw new Exception(GXMessages.get("InvalidReply"));
                            }
                        }
                        // Enable error reporting. It's OK if this fails.
                        sendCommand("AT+CMEE\r", commadWaitTime, null, false);
                        // Enable verbode error code,
                        reply = sendCommand("AT+CMEE=2\r", commadWaitTime, null, false);
                        if (!reply.equals("OK")) {
                            // Enable numeric error codes
                            sendCommand("AT+CMEE=1\r", commadWaitTime, null, false);
                        }
                        reply = sendCommand("AT+CPIN=?\r", commadWaitTime, null, false);
                        boolean pinSupported = reply.equals("OK");
                        // Is PIN Code supported.
                        if (pinSupported) {
                            // Check PIN-Code
                            reply = sendCommand("AT+CPIN?\r", commadWaitTime, null, false);
                            if (reply.contains("ERROR:")) {
                                throw new RuntimeException(GXMessages.get("PinReadFailed", getError(reply)));
                            }
                            // If PIN code is needed.
                            if (!reply.equals("+CPIN: READY")) {
                                if (pin == null || pin.equals("")) {
                                    throw new RuntimeException(GXMessages.get("PinRequired"));
                                }
                                reply = sendCommand(String.format("AT+CPIN=\"%1$s\"\r", pin), commadWaitTime, null,
                                        false);
                                if (!reply.equals("OK")) {
                                    throw new RuntimeException(GXMessages.get("PinSetFailed", getError(reply)));
                                }
                                // Ask PIN Code again.
                                reply = sendCommand("AT+CPIN?\r", commadWaitTime, null, false);
                                if (!reply.equals("OK")) {
                                    throw new RuntimeException(GXMessages.get("PinSetFailed", getError(reply)));
                                }
                            }
                        }

                        progress = Progress.CONNECTING;
                        if (phoneNumber == null || phoneNumber.length() == 0) {
                            sendCommand("ATD\r\n", connectionWaitTime, null, true);
                        } else {
                            sendCommand("ATD" + phoneNumber + "\r\n", connectionWaitTime, null, true);
                        }
                        progress = Progress.CONNECTED;
                    }
                }
            } catch (Exception ex) {
                closeTransport();
                throw ex;
            }
            notifyMediaStateChange(MediaState.OPEN);
        } catch (Exception ex) {
            closeTransport();
            throw ex;
        }
    }

    /**
     * Send bytes to the serial port.
     *
     * @param value
     *            Bytes to send.
     */
    private void writeSerial(final byte[] value) {
        try {
            transport.send(value, null);
        } catch (RuntimeException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new java.util.concurrent.CompletionException(ex);
        }
    }

    /** Sends a modem command and updates protocol counters. */
    private void sendBytes(final byte[] value) {
        if (trace == TraceLevel.VERBOSE) {
            notifyTrace(new TraceEventArgs(TraceTypes.SENT, value));
        }
        // Reset last position if end of packet is used.
        synchronized (syncBase.getSync()) {
            syncBase.resetLastPosition();
        }
        writeSerial(value);
        addBytesSent(value.length);
    }

    /**
     * Send command to the serial port.
     *
     * @param cmd
     *            Command string to send.
     * @param wt
     *            Wait time.
     * @param commandEop
     *            End of command.
     * @param throwError
     *            Is error thrown is reply message is not received.
     * @return Received reply.
     */
    private String sendCommand(final String cmd, final int wt, final String commandEop, final boolean throwError) {
        ReceiveParameters<String> p = new ReceiveParameters<String>(String.class);
        p.setWaitTime(wt);
        if (commandEop != null) {
            p.setEop(commandEop);

        } else {
            p.setEop("\r\n");
        }
        if (p.getEop().equals("")) {
            p.setEop(null);
            p.setCount(cmd.length());
        }
        try {
            sendBytes(cmd.getBytes("ASCII"));
        } catch (UnsupportedEncodingException ex) {
            throw new RuntimeException(ex.getMessage());
        }
        StringBuilder sb = new StringBuilder();
        int index = -1;
        String reply = "";
        while (index == -1) {
            if (!receive(p)) {
                if (throwError) {
                    throw new RuntimeException(GXMessages.get("ModemNoAnswer"));
                }
                return "";
            }
            sb.append(p.getReply());
            reply = sb.toString();
            // Remove echo.
            if (sb.length() >= cmd.length() && reply.startsWith(cmd)) {
                sb.delete(0, cmd.length());
                reply = sb.toString();
                // Remove echo and return if we are not expecting reply.
                if (commandEop != null && commandEop.equals("")) {
                    return "";
                }
            }
            if (commandEop != null) {
                index = reply.lastIndexOf(commandEop);
            } else if (reply.length() > MIN_REPLY_SIZE) {
                index = reply.lastIndexOf("\r\nOK\r\n");
                if (index == -1) {
                    index = reply.lastIndexOf("ERROR:");
                    if (index == -1) {
                        index = reply.lastIndexOf("CONNECT");
                        if (index == -1) {
                            index = reply.lastIndexOf("NO CARRIER");
                            if (index != -1) {
                                String details = "";
                                int start = reply.indexOf("CAUSE:");
                                if (start != -1) {
                                    if (start < index) {
                                        details = reply.substring(start, index).trim();
                                    } else {
                                        details = reply.substring(start).trim();
                                    }
                                }
                                throw new RuntimeException(GXMessages.get("CallNoCarrier", details,
                                        sendCommand("AT+CEER\r", wt, null, false)));
                            }
                            if (reply.lastIndexOf("ERROR") != -1) {
                                throw new RuntimeException(GXMessages.get("CallFailed"));
                            }
                            if (reply.lastIndexOf("BUSY") != -1) {
                                throw new RuntimeException(GXMessages.get("CallBusy"));
                            }
                        }
                    }
                } else if (index != 0) {
                    // If there is a message before OK show it.
                    reply = reply.substring(0, index);
                    index = 0;
                }
            }
            p.setReply(null);
        }
        if (index != 0 && commandEop == null) {
            reply = reply.substring(0, 0) + reply.substring(0 + index);
        }
        reply = reply.trim();
        return reply;
    }

    /** Releases transport resources, including a partially acquired connection. */
    @Override
    protected final void closeTransport() {
        syncBase.close();
        boolean wasOpen = transport.isOpen();
        try {
            if (wasOpen) {
                notifyMediaStateChange(MediaState.CLOSING);
            }
        } finally {
            try {
                transport.close();
            } finally {
                progress = Progress.NONE;
                if (wasOpen) {
                    resetBytesSent();
                    notifyMediaStateChange(MediaState.CLOSED);
                }
            }
        }
    }

    /**
     * Used baud rate for communication. Can be changed without disconnecting.
     *
     * @return Used baud rate.
     */
    public final BaudRate getBaudRate() {
        return transport.getBaudRate();
    }

    /**
     * Set new baud rate.
     *
     * @param value
     *            New baud rate.
     */
    public final void setBaudRate(final BaudRate value) {
        boolean change = getBaudRate() != value;
        if (change) {
            transport.setBaudRate(value);
            notifyPropertyChanged("BaudRate");
        }
    }

    /**
     * Gets the phone number.
     *
     * @return Phone number.
     */
    public final String getPhoneNumber() {
        return phoneNumber;
    }

    /**
     * Sets the phone number.
     *
     * @param value
     *            Phone number.
     */
    public final void setPhoneNumber(final String value) {
        boolean change = phoneNumber == null || phoneNumber.equalsIgnoreCase(value);
        phoneNumber = value;
        if (change) {
            notifyPropertyChanged("BaudRate");
        }
    }

    /**
     * Get PIN Code.
     *
     * @return PIN Code.
     */
    public final String getPINCode() {
        return pin;
    }

    /**
     * Set PIN Code.
     *
     * @param value
     *            PIN Code.
     */
    public final void setPINCode(final String value) {
        pin = value;
    }

    /**
     * Gets how long (milliseconds) modem answer is waited when connection is
     * made.
     *
     * @return Wait time in milliseconds.
     */
    public final int getConnectionWaitTime() {
        return connectionWaitTime;
    }

    /**
     * Sets how long (milliseconds) modem answer is waited when connection is
     * made.
     *
     * @param value
     *            Wait time in milliseconds.
     */
    public final void setConnectionWaitTime(final int value) {
        boolean change = connectionWaitTime != value;
        connectionWaitTime = value;
        if (change) {
            notifyPropertyChanged("ConnectionWaitTime");
        }
    }

    /**
     * Gets how long (milliseconds) modem answer is waited when command is send
     * for the modem.
     *
     * @return Wait time in milliseconds.
     */
    public final int getCommandWaitTime() {
        return commadWaitTime;
    }

    /**
     * Sets how long (milliseconds) modem answer is waited when command is send
     * for the modem.
     *
     * @param value
     *            Wait time in milliseconds.
     */
    public final void setCommandWaitTime(final int value) {
        boolean change = commadWaitTime != value;
        commadWaitTime = value;
        if (change) {
            notifyPropertyChanged("CommadWaitTime");
        }
    }

    /**
     * Get break state.
     *
     * @return True if the port is in a break state; otherwise, false.
     */
    public final boolean isBreakState() {
        return transport.getBreakState();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isBreakState()}
     * @deprecated Use {@link #isBreakState()} instead.
     */
    @Deprecated
    public final boolean getBreakState() {
        return isBreakState();
    }

    /**
     * Set break state.
     *
     * @param value
     *            True if the port is in a break state; otherwise, false.
     */
    public final void setBreakState(final boolean value) {
        boolean change;
        change = isBreakState() != value;
        if (change) {
            transport.setBreakState(value);
            notifyPropertyChanged("BreakState");
        }
    }

    /**
     * Gets the number of bytes in the receive buffer.
     *
     * @return Amount of read bytes.
     */
    public final int getBytesToRead() {
        return transport.getBytesToRead();
    }

    /**
     * Gets the number of bytes in the send buffer.
     *
     * @return Amount of bytes to write in the send buffer.
     */
    public final int getBytesToWrite() {
        return transport.getBytesToWrite();
    }

    /**
     * Gets the state of the Carrier Detect line for the port.
     *
     * @return Is Carrier Detect in holding state.
     */
    public final boolean isCdHolding() {
        return transport.getCDHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCdHolding()}
     * @deprecated Use {@link #isCdHolding()} instead.
     */
    @Deprecated
    public final boolean getCDHolding() {
        return isCdHolding();
    }

    /**
     * Gets the state of the Clear-to-Send line.
     *
     * @return Clear-to-Send state.
     */
    public final boolean isCtsHolding() {
        return transport.getCtsHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isCtsHolding()}
     * @deprecated Use {@link #isCtsHolding()} instead.
     */
    @Deprecated
    public final boolean getCtsHolding() {
        return isCtsHolding();
    }

    /**
     * Gets the standard length of data bits per byte.
     *
     * @return Amount of data bits.
     */
    public final int getDataBits() {
        return transport.getDataBits();
    }

    /**
     * Sets the standard length of data bits per byte.
     *
     * @param value
     *            Amount of data bits.
     */
    public final void setDataBits(final int value) {
        boolean change;
        change = getDataBits() != value;
        if (change) {
            transport.setDataBits(value);
            notifyPropertyChanged("DataBits");
        }
    }

    /**
     * Gets the state of the Data Set Ready (DSR) signal.
     *
     * @return Is Data Set Ready set.
     */
    public final boolean isDsrHolding() {
        return transport.getDsrHolding();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDsrHolding()}
     * @deprecated Use {@link #isDsrHolding()} instead.
     */
    @Deprecated
    public final boolean getDsrHolding() {
        return isDsrHolding();
    }

    /**
     * Get is Data Terminal Ready (DTR) signal enabled.
     *
     * @return Is DTR enabled.
     */
    public final boolean isDtrEnable() {
        return transport.getDtrEnable();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isDtrEnable()}
     * @deprecated Use {@link #isDtrEnable()} instead.
     */
    @Deprecated
    public final boolean getDtrEnable() {
        return isDtrEnable();
    }

    /**
     * Set is Data Terminal Ready (DTR) signal enabled.
     *
     * @param value
     *            Is DTR enabled.
     */
    public final void setDtrEnable(final boolean value) {
        boolean change;
        change = isDtrEnable() != value;
        transport.setDtrEnable(value);
        if (change) {
            notifyPropertyChanged("DtrEnable");
        }
    }

    /**
     * Gets the handshaking protocol for serial port transmission of data.
     *
     * @return Used handshake protocol.
     */
    public final Handshake getHandshake() {
        return transport.getHandshake();
    }

    /**
     * Sets the handshaking protocol for serial port transmission of data.
     *
     * @param value
     *            Handshake protocol.
     */
    public final void setHandshake(final Handshake value) {
        boolean change;
        change = getHandshake() != value;
        if (change) {
            transport.setHandshake(value);
            notifyPropertyChanged("Handshake");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final boolean isOpen() {
        return transport.isOpen();
    }

    /**
     * Gets the parity-checking protocol.
     *
     * @return Used parity.
     */
    public final Parity getParity() {
        return transport.getParity();
    }

    /**
     * Sets the parity-checking protocol.
     *
     * @param value
     *            Used parity.
     */
    public final void setParity(final Parity value) {
        boolean change;
        change = getParity() != value;
        if (change) {
            transport.setParity(value);
            notifyPropertyChanged("Parity");
        }
    }

    /**
     * Gets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @return Used serial port
     */
    public final String getPortName() {
        return transport.getPortName();
    }

    /**
     * Sets the port for communications, including but not limited to all
     * available COM ports.
     *
     * @param value
     *            Used serial port.
     */
    public final void setPortName(final String value) {
        boolean change;
        change = !value.equals(getPortName());
        transport.setPortName(value);
        if (change) {
            notifyPropertyChanged("PortName");
        }
    }

    /**
     * Gets the size of the serial port input buffer.
     *
     * @return Size of input buffer.
     */
    public final int getReadBufferSize() {
        return transport.getReadBufferSize();
    }

    /**
     * Sets the size of the serial port input buffer.
     *
     * @param value
     *            Size of input buffer.
     */
    public final void setReadBufferSize(final int value) {
        boolean change;
        change = getReadBufferSize() != value;
        if (change) {
            transport.setReadBufferSize(value);
            notifyPropertyChanged("ReadBufferSize");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @return Read timeout.
     */
    public final int getReadTimeout() {
        return transport.getReadTimeout();
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a read
     * operation does not finish.
     *
     * @param value
     *            Read timeout.
     */
    public final void setReadTimeout(final int value) {
        boolean change = transport.getReadTimeout() != value;
        transport.setReadTimeout(value);
        if (change) {
            notifyPropertyChanged("ReadTimeout");
        }
    }

    /**
     * Gets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @return Is RTS enabled.
     */
    public final boolean isRtsEnable() {
        return transport.getRtsEnable();
    }

    /**
     * Returns the value using the legacy accessor.
     * @return the same value as {@link #isRtsEnable()}
     * @deprecated Use {@link #isRtsEnable()} instead.
     */
    @Deprecated
    public final boolean getRtsEnable() {
        return isRtsEnable();
    }

    /**
     * Sets a value indicating whether the Request to Send (RTS) signal is
     * enabled during serial communication.
     *
     * @param value
     *            Is RTS enabled.
     */
    public final void setRtsEnable(final boolean value) {
        boolean change;
        change = isRtsEnable() != value;
        transport.setRtsEnable(value);
        if (change) {
            notifyPropertyChanged("RtsEnable");
        }
    }

    /**
     * Gets the standard number of stop bits per byte.
     *
     * @return Used stop bits.
     */
    public final StopBits getStopBits() {
        return transport.getStopBits();
    }

    /**
     * Sets the standard number of stop bits per byte.
     *
     * @param value
     *            Used stop bits.
     */
    public final void setStopBits(final StopBits value) {
        boolean change;
        change = getStopBits() != value;
        if (change) {
            transport.setStopBits(value);
            notifyPropertyChanged("StopBits");
        }
    }

    /**
     * Gets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @return Used time out.
     */
    public final int getWriteTimeout() {
        return transport.getWriteTimeout();
    }

    /**
     * Sets the number of milliseconds before a time-out occurs when a write
     * operation does not finish.
     *
     * @param value
     *            Used time out.
     */
    public final void setWriteTimeout(final int value) {
        boolean change = transport.getWriteTimeout() != value;
        if (change) {
            transport.setWriteTimeout(value);
            notifyPropertyChanged("WriteTimeout");
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getSettings() {
        StringBuilder sb = new StringBuilder();
        String nl = System.getProperty("line.separator");

        if (pin != null && !pin.isEmpty()) {
            sb.append("<PIN>");
            sb.append(pin);
            sb.append("</PIN>");
            sb.append(nl);
        }

        if (phoneNumber != null && !phoneNumber.isEmpty()) {
            sb.append("<Number>");
            sb.append(phoneNumber);
            sb.append("</Number>");
            sb.append(nl);
        }
        if (server) {
            sb.append("<Server>");
            sb.append("1");
            sb.append("</Server>");
            sb.append(nl);
        }
        sb.append(transport.getSettings());
        if (initializeCommands != null && initializeCommands.length != 0) {
            sb.append("<Init>");
            for (String it : initializeCommands) {
                sb.append(it);
                sb.append(';');
            }
            // Remove last ;
            sb.setLength(sb.length() - 1);
            sb.append("</Init>");
            sb.append(nl);
        }
        return sb.toString();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setSettings(final String value) {
        // Reset to default values.
        transport.setSettings("");
        phoneNumber = "";
        server = false;
        initializeCommands = new String[0];
        if (value != null && !value.isEmpty()) {
            try {
                DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
                DocumentBuilder builder = factory.newDocumentBuilder();
                StringBuilder sb = new StringBuilder();
                if (value.startsWith("<?xml version=\"1.0\"?>")) {
                    sb.append(value);
                } else {
                    String nl = System.getProperty("line.separator");
                    sb.append("<?xml version=\"1.0\"?>\r\n");
                    sb.append(nl);
                    sb.append("<Net>");
                    sb.append(value);
                    sb.append(nl);
                    sb.append("</Net>");
                }
                InputSource is = new InputSource(new StringReader(sb.toString()));
                Document doc = builder.parse(is);
                doc.getDocumentElement().normalize();
                NodeList nList = doc.getChildNodes();
                if (nList.getLength() != 1) {
                    throw new IllegalArgumentException(GXMessages.get("InvalidXmlRoot"));
                }
                nList = nList.item(0).getChildNodes();
                for (int pos = 0; pos < nList.getLength(); ++pos) {
                    Node it = nList.item(pos);
                    if (it.getNodeType() == Node.ELEMENT_NODE) {
                        if ("Port".equalsIgnoreCase(it.getNodeName())) {
                            setPortName(it.getFirstChild().getNodeValue());
                        } else if ("BaudRate".equalsIgnoreCase(it.getNodeName())) {
                            setBaudRate(BaudRate.forValue(Integer.parseInt(it.getFirstChild().getNodeValue())));
                        } else if ("StopBits".equalsIgnoreCase(it.getNodeName())) {
                            setStopBits(StopBits.values()[Integer.parseInt(it.getFirstChild().getNodeValue())]);
                        } else if ("Parity".equalsIgnoreCase(it.getNodeName())) {
                            setParity(Parity.values()[Integer.parseInt(it.getFirstChild().getNodeValue())]);
                        } else if ("DataBits".equalsIgnoreCase(it.getNodeName())) {
                            setDataBits(Integer.parseInt(it.getFirstChild().getNodeValue()));
                        } else if ("Number".equalsIgnoreCase(it.getNodeName())) {
                            setPhoneNumber(it.getFirstChild().getNodeValue());
                        } else if ("PIN".equalsIgnoreCase(it.getNodeName())) {
                            setPINCode(it.getFirstChild().getNodeValue());
                        } else if ("Server".equalsIgnoreCase(it.getNodeName())) {
                            server = true;
                        } else if ("Init".equalsIgnoreCase(it.getNodeName())) {
                            initializeCommands = it.getFirstChild().getNodeValue().split("[;]");
                        }
                    }
                }
            } catch (Exception e) {
                throw new RuntimeException(e.getMessage());
            }
        }
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void copy(final Object target) {
        GXTerminal tmp = (GXTerminal) target;
        setPortName(tmp.getPortName());
        setBaudRate(tmp.getBaudRate());
        setStopBits(tmp.getStopBits());
        setParity(tmp.getParity());
        setDataBits(tmp.getDataBits());
        setPINCode(tmp.getPINCode());
        setInitializeCommands(getInitializeCommands());
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getName() {
        return getPortName();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final String getMediaType() {
        return "Terminal";
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void validate() {
        if (getPortName() == null || getPortName().length() == 0) {
            throw new RuntimeException(GXMessages.get("InvalidPortName"));
        }
    }

    /**
     * Get modem initial settings.
     *
     * @return Initialize commands.
     */
    public final String[] getInitializeCommands() {
        return initializeCommands;
    }

    /**
     * Set modem initial settings.
     *
     * @param value
     *            Initialize commands.
     */
    public final void setInitializeCommands(final String[] value) {
        initializeCommands = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final Object getEop() {
        return eop;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public final void setEop(final Object value) {
        eop = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getReceiveDelay() {
        return transport.getReceiveDelay();
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setReceiveDelay(final int value) {
        transport.setReceiveDelay(value);
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public int getAsyncWaitTime() {
        return asyncWaitTime;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public void setAsyncWaitTime(final int value) {
        asyncWaitTime = value;
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public Object getAsyncWaitHandle() {
        return null;
    }

    /** {@inheritDoc} */
    @Override
    public final CompletableFuture<Void> sendAsync(final byte[] data, final String receiver) {
        return executeWrite(() -> {
            sendTransport(data, receiver);
            return null;
        });
    }

    /** {@inheritDoc} */
    @Override
    protected final String mediaMessage(final String key) {
        return GXMessages.get(key);
    }
}
