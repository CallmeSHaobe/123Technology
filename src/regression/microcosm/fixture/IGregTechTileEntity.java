package gregtech.api.interfaces.tileentity;

import java.util.UUID;

public interface IGregTechTileEntity {

    UUID getOwnerUuid();

    default int getXCoord() { return 1; }
    default short getYCoord() { return 2; }
    default int getZCoord() { return 3; }
    default void markDirty() {}
}
