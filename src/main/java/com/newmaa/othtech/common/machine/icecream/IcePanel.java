package com.newmaa.othtech.common.machine.icecream;

/** Wire layout shared by the shop, its order and maintenance systems, and each player's terminal. */
public final class IcePanel {

    private IcePanel() {}

    public static final int SIZE = 80;
    public static final int ORDERS = 24;
    public static final int MECHANICS = 56;

    public static final int REVISION = 0;
    public static final int UPGRADES = 1;
    public static final int UPGRADES_HI = 2;
    public static final int INCIDENTS = 3;
    public static final int INCIDENTS_HI = 4;
    public static final int REPORTS = 5;
    public static final int REPORTS_HI = 6;
    public static final int PENDING = 7;
    public static final int COINS = 8;
    public static final int CLAIMED = 9;
    public static final int OPENED = 10;
    public static final int PAUSED = 11;
    public static final int POWER_LIMIT = 12;
    public static final int STATUS = 13;
    public static final int COMPLETED = 14;
    public static final int FORMED = 15;
    public static final int ENABLED = 16;
    public static final int PROGRESS = 17;
    public static final int BATCH = 18;
    public static final int CAPACITY = 19;
    public static final int PRICE = 20;
    public static final int SERVICE = 21;
    public static final int DECOR = 22;
    public static final int RESULT = 23;

    public static final int TASK = 24;
    public static final int TICKS = 25;
    public static final int QUANTITY = 26;
    public static final int ORDER_PRICE = 27;
    public static final int PREPAID = 28;
    public static final int LOST = 29;
    public static final int USED = 30;
    public static final int VOUCHERS = 31;
    public static final int UNCLAIMED = 32;
    public static final int NO_VOUCHER = 33;
    public static final int SOLD = 34;
    public static final int YESTERDAY = 35;
    public static final int LEFT = 36;
    public static final int RIGHT = 37;
    public static final int INVOICES = 38;
    public static final int QUOTA_STOP = 39;
    public static final int DELIVERED = 40;
    public static final int CHARGED = 41;
    public static final int NOTICES = 42;
    public static final int INSPECTED = 43;

    public static final int FAULT = 56;
    public static final int PART = 57;
    public static final int COOLING = 58;
    public static final int STOPPED = 59;
    public static final int SCRAPPED = 60;
    public static final int RPM = 61;
    public static final int CURRENT = 62;
    public static final int FROZEN_GEAR = 63;

    // ===================== Terminal actions =====================

    public static final int INSTALL = 1;
    public static final int COMMISSION = 2;
    public static final int CANCEL = 3;
    public static final int RESUME = 4;
    public static final int CLAIM = 5;
    public static final int FEEDBACK = 6;
    public static final int SWITCH = 7;

    /** Resolve a drag against the current repair step and the model's upgrade-node ID. */
    public static int toolAction(int fault, boolean jammed, int part) {
        if (part == 0 && jammed) return 162;
        switch (fault) {
            case 1:
                return part == 8 ? 161 : -1;
            case IceMechanics.THAWED:
            case IceMechanics.WATER:
                return part == 11 ? 153 : -1;
            case IceMechanics.DRAIN_PROBE:
                return part == 12 ? 153 : -1;
            case IceMechanics.OPEN_VALVE:
                return part == 11 ? 154 : -1;
            case IceMechanics.BACKFLOW:
                return part == 15 ? 154 : -1;
            case IceMechanics.FOAM:
            case IceMechanics.ZERO:
                return part == 12 ? 157 : -1;
            case IceMechanics.STUCK:
                return part == 10 ? 160 : -1;
            default:
                return -1;
        }
    }
}
