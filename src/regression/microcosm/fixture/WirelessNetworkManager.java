package gregtech.common.misc;

import java.math.BigInteger;
import java.util.UUID;

public final class WirelessNetworkManager {

    public static final UUID OWNER = UUID.randomUUID();
    public static BigInteger balance;
    public static int debits, credits;

    public static BigInteger getUserEU(UUID user) {
        if (!OWNER.equals(user)) throw new AssertionError("Wrong account");
        return balance;
    }

    public static boolean addEUToGlobalEnergyMap(UUID user, BigInteger delta) {
        BigInteger next = getUserEU(user).add(delta);
        if (next.signum() < 0) return false;
        balance = next;
        if (delta.signum() < 0) debits++;
        else credits++;
        return true;
    }
}
