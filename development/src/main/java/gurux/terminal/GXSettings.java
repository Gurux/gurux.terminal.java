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

import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;

import javax.swing.DefaultComboBoxModel;
import javax.swing.JComponent;
import javax.swing.JOptionPane;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;

import gurux.io.BaudRate;
import gurux.io.Parity;
import gurux.io.StopBits;

/**
 * Terminal settings dialog.
 */
class GXSettings extends javax.swing.JDialog implements ActionListener {
    /**
     * Serialization version.
     */
    private static final long serialVersionUID = 1L;
    /**
     * Has user accept changes.
     */
    private boolean accepted;
    /**
     * Parent media component.
     */
    private final GXTerminal target;

    /**
     * Baud rate combo box.
     */
    private javax.swing.JComboBox<String> baudRateCB;
    /**
     * Baud rate label.
     */
    private javax.swing.JLabel baudRateLbl;
    /**
     * Baud rate panel.
     */
    private javax.swing.JPanel baudRatePanel;
    /**
     * Cancel button.
     */
    private javax.swing.JButton cancelBtn;
    /**
     * Data bits.
     */
    private javax.swing.JComboBox<String> dataBitsCB;
    /**
     * Data bits label.
     */
    private javax.swing.JLabel dataBitsLbl;
    /**
     * Data bits panel.
     */
    private javax.swing.JPanel dataBitsPanel;
    /**
     * OK Button.
     */
    private javax.swing.JButton okBtn;
    /**
     * PIN code panel.
     */
    private javax.swing.JPanel pinCodePanel;
    /**
     * PIN code text box.
     */
    private javax.swing.JTextField pinCodeTB;
    /**
     * Parity combo box.
     */
    private javax.swing.JComboBox<String> parityCB;
    /**
     * Parity label.
     */
    private javax.swing.JLabel parityLbl;
    /**
     * Parity panel.
     */
    private javax.swing.JPanel parityPanel;
    /**
     * Phone number label.
     */
    private javax.swing.JLabel phoneNumberLbl;
    /**
     * PIN Code label.
     */
    private javax.swing.JLabel pinCodeLbl;
    /**
     * Phone number panel.
     */
    private javax.swing.JPanel phoneNumberPanel;
    /**
     * Phone number text box.
     */
    private javax.swing.JTextField phoneNumberTB;
    /**
     * Serial port combo box.
     */
    private javax.swing.JComboBox<String> portCB;
    /**
     * Serial port label.
     */
    private javax.swing.JLabel portLbl;
    /**
     * Serial port panel.
     */
    private javax.swing.JPanel portPanel;
    /**
     * Stop bits combo box.
     */
    private javax.swing.JComboBox<String> stopBitsCB;
    /**
     * Stop bits label.
     */
    private javax.swing.JLabel stopBitsLbl;
    /**
     * Stop bits panel.
     */
    private javax.swing.JPanel stopBitsPanel;
    /**
     * Main panel.
     */
    private javax.swing.JPanel jPanel1;

    /**
     * Creates new form GXSettings.
     *
     * @param parent
     *            Parent frame.
     * @param modal
     *            Is Dialog shown as modal.
     * @param comp
     *            Media component where settings are get and set.
     */
    GXSettings(final java.awt.Frame parent, final boolean modal,
            final GXTerminal comp) {
        super(parent, modal);
        super.setLocationRelativeTo(parent);
        setLocale(java.util.Locale.getDefault(java.util.Locale.Category.DISPLAY));
        initComponents();
        setTitle(GXMessages.get("SettingsTxt"));
        target = comp;
        String[] ports = GXTerminal.getPortNames();
        portCB.setModel(new DefaultComboBoxModel<String>(ports));
        BaudRate[] rates = GXTerminal.getAvailableBaudRates(null);
        baudRateCB
                .setModel(new DefaultComboBoxModel<String>(getStrings(rates)));
        // CHECKSTYLE:OFF
        int[] dataBits = new int[] { 7, 8 };
        // CHECKSTYLE:ON
        dataBitsCB.setModel(
                new DefaultComboBoxModel<String>(getStrings(dataBits)));
        String[] parity =
                new String[] { GXMessages.get("ParityNone"),
                        GXMessages.get("ParityOdd"), GXMessages.get("ParityEven"),
                        GXMessages.get("ParityMark"), GXMessages.get("ParitySpace") };
        parityCB.setModel(new DefaultComboBoxModel<String>(parity));
        String[] stopBits = new String[] { GXMessages.get("StopBitsOne"),
                GXMessages.get("StopBitsOnePointFive"), GXMessages.get("StopBitsTwo") };
        stopBitsCB.setModel(new DefaultComboBoxModel<String>(stopBits));
        phoneNumberTB.setText(target.getPhoneNumber());
        this.pinCodeTB.setText(target.getPINCode());
        this.portCB.setSelectedItem(target.getPortName());
        this.baudRateCB.setSelectedItem(String.valueOf(target.getBaudRate()));
        this.dataBitsCB.setSelectedItem(String.valueOf(target.getDataBits()));
        this.parityCB.setSelectedItem(findParity(target.getParity()));
        this.stopBitsCB.setSelectedItem(findStopBit(target.getStopBits()));
    }

    /**
     * Has user accept changes.
     *
     * @return True, if user has accept changes.
     */
    public boolean isAccepted() {
        return accepted;
    }

    /**
     * If user press ESC.
     *
     * @param e event delivered by the registered source
     */
    @Override
    public void actionPerformed(final ActionEvent e) {
        this.dispose();
    }

    /**
     * Convert stop bit enumeration to string.
     *
     * @param stopBits
     *            Stop bit enumeration value.
     * @return Stop bit as a string.
     */
    final String findStopBit(final StopBits stopBits) {
        switch (stopBits) {
        case ONE:
            return GXMessages.get("StopBitsOne");
        case TWO:
            return GXMessages.get("StopBitsTwo");
        case ONE_POINT_FIVE:
            return GXMessages.get("StopBitsOnePointFive");
        default:
        }
        return "";
    }

    /**
     * Convert parity enumeration value to string.
     *
     * @param parity
     *            Parity enumeration value.
     * @return Parity as a string.
     */
    final String findParity(final Parity parity) {
        switch (parity) {
        case NONE:
            return GXMessages.get("ParityNone");
        case ODD:
            return GXMessages.get("ParityOdd");
        case EVEN:
            return GXMessages.get("ParityEven");
        case MARK:
            return GXMessages.get("ParityMark");
        case SPACE:
            return GXMessages.get("ParitySpace");
        default:
        }
        return "";
    }

    /**
     * Convert array of integers to string.
     *
     * @param list
     *            Array of integer values.
     * @return Array of string values.
     */
    final String[] getStrings(final BaudRate[] list) {
        String[] tmp = new String[list.length];
        int pos = 0;
        for (BaudRate it : list) {
            tmp[pos] = String.valueOf(it.getValue());
            ++pos;
        }
        return tmp;
    }

    /**
     * Convert array of integers to string.
     *
     * @param list
     *            Array of integer values.
     * @return Array of string values.
     */
    final String[] getStrings(final int[] list) {
        String[] tmp = new String[list.length];
        int pos = 0;
        for (int it : list) {
            tmp[pos] = String.valueOf(it);
            ++pos;
        }
        return tmp;
    }

    /**
     * Initialize components.
     */
    // CHECKSTYLE:OFF
    /**
     * Creates and arranges the window controls and registers their action listeners.
     */
    private void initComponents() {

        jPanel1 = new javax.swing.JPanel();
        phoneNumberPanel = new javax.swing.JPanel();
        phoneNumberLbl = new javax.swing.JLabel();
        phoneNumberTB = new javax.swing.JTextField();
        pinCodePanel = new javax.swing.JPanel();
        pinCodeLbl = new javax.swing.JLabel();
        pinCodeTB = new javax.swing.JTextField();
        portPanel = new javax.swing.JPanel();
        portLbl = new javax.swing.JLabel();
        portCB = new javax.swing.JComboBox<String>();
        baudRatePanel = new javax.swing.JPanel();
        baudRateLbl = new javax.swing.JLabel();
        baudRateCB = new javax.swing.JComboBox<String>();
        dataBitsPanel = new javax.swing.JPanel();
        dataBitsLbl = new javax.swing.JLabel();
        dataBitsCB = new javax.swing.JComboBox<String>();
        parityPanel = new javax.swing.JPanel();
        parityLbl = new javax.swing.JLabel();
        parityCB = new javax.swing.JComboBox<String>();
        stopBitsPanel = new javax.swing.JPanel();
        stopBitsLbl = new javax.swing.JLabel();
        stopBitsCB = new javax.swing.JComboBox<String>();
        okBtn = new javax.swing.JButton();
        cancelBtn = new javax.swing.JButton();

        setDefaultCloseOperation(javax.swing.WindowConstants.DISPOSE_ON_CLOSE);

        phoneNumberPanel.setPreferredSize(new java.awt.Dimension(298, 33));

        phoneNumberLbl.setText(GXMessages.get("PhoneNumberTxt"));

        javax.swing.GroupLayout phoneNumberPanelLayout =
                new javax.swing.GroupLayout(phoneNumberPanel);
        phoneNumberPanel.setLayout(phoneNumberPanelLayout);
        phoneNumberPanelLayout.setHorizontalGroup(phoneNumberPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(phoneNumberPanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(phoneNumberLbl)
                        .addGap(18, 18, 18)
                        .addComponent(phoneNumberTB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 211,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        phoneNumberPanelLayout.setVerticalGroup(phoneNumberPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        phoneNumberPanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(phoneNumberPanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(phoneNumberLbl)
                                        .addComponent(phoneNumberTB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(367, 367, 367)));

        pinCodePanel.setPreferredSize(new java.awt.Dimension(298, 35));

        pinCodeLbl.setText(GXMessages.get("PinCodeTxt"));

        javax.swing.GroupLayout pINCodePanelLayout =
                new javax.swing.GroupLayout(pinCodePanel);
        pinCodePanel.setLayout(pINCodePanelLayout);
        pINCodePanelLayout.setHorizontalGroup(pINCodePanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(pINCodePanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(pinCodeLbl)
                        .addGap(41, 41, 41)
                        .addComponent(pinCodeTB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 213,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        pINCodePanelLayout.setVerticalGroup(pINCodePanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        pINCodePanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(pINCodePanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(pinCodeLbl)
                                        .addComponent(pinCodeTB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addContainerGap()));

        portPanel.setPreferredSize(new java.awt.Dimension(298, 35));

        portLbl.setText(GXMessages.get("PortTxt"));

        portCB.setModel(
                new javax.swing.DefaultComboBoxModel<String>(new String[0]));

        javax.swing.GroupLayout portPanelLayout =
                new javax.swing.GroupLayout(portPanel);
        portPanel.setLayout(portPanelLayout);
        portPanelLayout.setHorizontalGroup(portPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(portPanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(portLbl)
                        .addGap(70, 70, 70)
                        .addComponent(portCB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 208,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        portPanelLayout.setVerticalGroup(portPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        portPanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(portPanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(portLbl)
                                        .addComponent(portCB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addContainerGap()));

        baudRatePanel.setPreferredSize(new java.awt.Dimension(218, 35));

        baudRateLbl.setText(GXMessages.get("BaudRateTxt"));

        baudRateCB.setModel(
                new javax.swing.DefaultComboBoxModel<String>(new String[0]));

        javax.swing.GroupLayout baudRatePanelLayout =
                new javax.swing.GroupLayout(baudRatePanel);
        baudRatePanel.setLayout(baudRatePanelLayout);
        baudRatePanelLayout.setHorizontalGroup(baudRatePanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(baudRatePanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(baudRateLbl)
                        .addGap(41, 41, 41)
                        .addComponent(baudRateCB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 208,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        baudRatePanelLayout.setVerticalGroup(baudRatePanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        baudRatePanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(baudRatePanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(baudRateLbl)
                                        .addComponent(baudRateCB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addContainerGap()));

        dataBitsPanel.setPreferredSize(new java.awt.Dimension(220, 35));

        dataBitsLbl.setText(GXMessages.get("DataBitsTxt"));

        dataBitsCB.setModel(
                new javax.swing.DefaultComboBoxModel<String>(new String[0]));

        javax.swing.GroupLayout dataBitsPanelLayout =
                new javax.swing.GroupLayout(dataBitsPanel);
        dataBitsPanel.setLayout(dataBitsPanelLayout);
        dataBitsPanelLayout.setHorizontalGroup(dataBitsPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(dataBitsPanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(dataBitsLbl)
                        .addGap(50, 50, 50)
                        .addComponent(dataBitsCB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 205,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        dataBitsPanelLayout.setVerticalGroup(dataBitsPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        dataBitsPanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(dataBitsPanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.LEADING)
                                        .addComponent(dataBitsCB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE)
                                        .addComponent(dataBitsLbl))
                                .addGap(14, 14, 14)));

        parityPanel.setPreferredSize(new java.awt.Dimension(219, 35));

        parityLbl.setText(GXMessages.get("ParityTxt"));

        parityCB.setModel(
                new javax.swing.DefaultComboBoxModel<String>(new String[0]));

        javax.swing.GroupLayout parityPanelLayout =
                new javax.swing.GroupLayout(parityPanel);
        parityPanel.setLayout(parityPanelLayout);
        parityPanelLayout.setHorizontalGroup(parityPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(parityPanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(parityLbl)
                        .addGap(64, 64, 64)
                        .addComponent(parityCB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 207,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));
        parityPanelLayout.setVerticalGroup(parityPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        parityPanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(parityPanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(parityLbl)
                                        .addComponent(parityCB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(17, 17, 17)));

        stopBitsLbl.setText(GXMessages.get("StopBitsTxt"));

        stopBitsCB.setModel(
                new javax.swing.DefaultComboBoxModel<String>(new String[0]));

        javax.swing.GroupLayout stopBitsPanelLayout =
                new javax.swing.GroupLayout(stopBitsPanel);
        stopBitsPanel.setLayout(stopBitsPanelLayout);
        stopBitsPanelLayout.setHorizontalGroup(stopBitsPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(stopBitsPanelLayout.createSequentialGroup()
                        .addContainerGap().addComponent(stopBitsLbl)
                        .addGap(49, 49, 49)
                        .addComponent(stopBitsCB,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 207,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(58, Short.MAX_VALUE)));
        stopBitsPanelLayout.setVerticalGroup(stopBitsPanelLayout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(javax.swing.GroupLayout.Alignment.TRAILING,
                        stopBitsPanelLayout.createSequentialGroup()
                                .addContainerGap(
                                        javax.swing.GroupLayout.DEFAULT_SIZE,
                                        Short.MAX_VALUE)
                                .addGroup(stopBitsPanelLayout
                                        .createParallelGroup(
                                                javax.swing.GroupLayout.Alignment.BASELINE)
                                        .addComponent(stopBitsLbl)
                                        .addComponent(stopBitsCB,
                                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                                javax.swing.GroupLayout.PREFERRED_SIZE))
                                .addGap(45, 45, 45)));

        javax.swing.GroupLayout jPanel1Layout =
                new javax.swing.GroupLayout(jPanel1);
        jPanel1.setLayout(jPanel1Layout);
        jPanel1Layout.setHorizontalGroup(jPanel1Layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addComponent(phoneNumberPanel,
                        javax.swing.GroupLayout.DEFAULT_SIZE, 370,
                        Short.MAX_VALUE)
                .addComponent(pinCodePanel,
                        javax.swing.GroupLayout.DEFAULT_SIZE, 370,
                        Short.MAX_VALUE)
                .addComponent(portPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                        370, Short.MAX_VALUE)
                .addComponent(baudRatePanel,
                        javax.swing.GroupLayout.DEFAULT_SIZE, 370,
                        Short.MAX_VALUE)
                .addComponent(dataBitsPanel,
                        javax.swing.GroupLayout.DEFAULT_SIZE, 370,
                        Short.MAX_VALUE)
                .addComponent(parityPanel, javax.swing.GroupLayout.DEFAULT_SIZE,
                        370, Short.MAX_VALUE)
                .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(stopBitsPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(0, 0, Short.MAX_VALUE)));
        jPanel1Layout.setVerticalGroup(jPanel1Layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(jPanel1Layout.createSequentialGroup()
                        .addComponent(phoneNumberPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 41,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(pinCodePanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 42,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(portPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(baudRatePanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(dataBitsPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(parityPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE,
                                javax.swing.GroupLayout.DEFAULT_SIZE,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addPreferredGap(
                                javax.swing.LayoutStyle.ComponentPlacement.RELATED)
                        .addComponent(stopBitsPanel,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 44,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));

        okBtn.setText(GXMessages.get("OK"));
        okBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                okBtnActionPerformed(evt);
            }
        });

        cancelBtn.setText(GXMessages.get("Cancel"));
        cancelBtn.addActionListener(new java.awt.event.ActionListener() {
            /**
             * {@inheritDoc}
             */
            public void actionPerformed(java.awt.event.ActionEvent evt) {
                cancelBtnActionPerformed(evt);
            }
        });

        javax.swing.GroupLayout layout =
                new javax.swing.GroupLayout(getContentPane());
        getContentPane().setLayout(layout);
        layout.setHorizontalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup().addGroup(layout
                        .createParallelGroup(
                                javax.swing.GroupLayout.Alignment.TRAILING)
                        .addGroup(layout.createSequentialGroup()
                                .addComponent(okBtn)
                                .addPreferredGap(
                                        javax.swing.LayoutStyle.ComponentPlacement.UNRELATED)
                                .addComponent(cancelBtn))
                        .addComponent(jPanel1,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 321,
                                javax.swing.GroupLayout.PREFERRED_SIZE))
                        .addGap(0, 11, Short.MAX_VALUE)));
        layout.setVerticalGroup(layout
                .createParallelGroup(javax.swing.GroupLayout.Alignment.LEADING)
                .addGroup(layout.createSequentialGroup()
                        .addComponent(jPanel1,
                                javax.swing.GroupLayout.PREFERRED_SIZE, 310,
                                javax.swing.GroupLayout.PREFERRED_SIZE)
                        .addGap(18, 18, 18)
                        .addGroup(layout
                                .createParallelGroup(
                                        javax.swing.GroupLayout.Alignment.BASELINE)
                                .addComponent(cancelBtn).addComponent(okBtn))
                        .addContainerGap(javax.swing.GroupLayout.DEFAULT_SIZE,
                                Short.MAX_VALUE)));

        pack();
    }
    // CHECKSTYLE:ON

    /**
     * {@inheritDoc}
     */
    @Override
    protected JRootPane createRootPane() {
        KeyStroke stroke = KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0);
        JRootPane rootPane = new JRootPane();
        rootPane.registerKeyboardAction(this, stroke,
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        return rootPane;
    }

    /**
     * Accept changes.
     *
     * @param evt
     *            Action event parameter.
     */
    private void okBtnActionPerformed(final ActionEvent evt) {
        try {
            target.setPhoneNumber(phoneNumberTB.getText());
            target.setPINCode(this.pinCodeTB.getText());
            target.setPortName(this.portCB.getSelectedItem().toString());
            target.setBaudRate(BaudRate.forValue(Integer
                    .parseInt(this.baudRateCB.getSelectedItem().toString())));
            target.setDataBits(Integer
                    .parseInt(this.dataBitsCB.getSelectedItem().toString()));
            target.setParity(parityAt(this.parityCB.getSelectedIndex()));
            target.setStopBits(stopBitsAt(this.stopBitsCB.getSelectedIndex()));
            accepted = true;
            this.dispose();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    GXMessages.get(getLocale(), "InvalidSettings", ex.getMessage()));
        }
    }

    /**
     * Discard changes.
     *
     * @param evt
     *            Action event parameter.
     */
    private void cancelBtnActionPerformed(final ActionEvent evt) {
        this.dispose();
    }
    /**
     * Resolves a parity option independently of its translated display label.
     * @param index selected option in none, odd, even, mark, space order
     * @return parity represented by the selected option
     * @throws IndexOutOfBoundsException if the index is outside the options
     */
    static gurux.io.Parity parityAt(final int index) {
        return new gurux.io.Parity[] { gurux.io.Parity.NONE, gurux.io.Parity.ODD,
                gurux.io.Parity.EVEN, gurux.io.Parity.MARK, gurux.io.Parity.SPACE }[index];
    }

    /**
     * Resolves stop bits independently of the translated display label.
     * @param index selected option in one, one-and-a-half, two order
     * @return stop bits represented by the selected option
     * @throws IndexOutOfBoundsException if the index is outside the options
     */
    static gurux.io.StopBits stopBitsAt(final int index) {
        return new gurux.io.StopBits[] { gurux.io.StopBits.ONE,
                gurux.io.StopBits.ONE_POINT_FIVE, gurux.io.StopBits.TWO }[index];
    }
}
