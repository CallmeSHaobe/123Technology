package com.newmaa.othtech.common.dimensions.solar;

import java.util.HashMap;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.WorldSavedData;

import com.newmaa.othtech.common.dimensions.corona.CoronaSavedData;

/** World-local positions, deliberately independent of loaded chunks or live TileEntities. */
public final class SolarFieldSavedData extends WorldSavedData {

    private static final String KEY = "oth_solar_fields";
    private final Map<Long, Boolean> sources = new HashMap<>();

    public SolarFieldSavedData(String key) {
        super(key);
    }

    static SolarFieldSavedData get(World world) {
        SolarFieldSavedData result = (SolarFieldSavedData) world.perWorldStorage
            .loadData(SolarFieldSavedData.class, KEY);
        if (result == null) {
            result = new SolarFieldSavedData(KEY);
            world.perWorldStorage.setData(KEY, result);
        }
        return result;
    }

    void set(int x, int y, int z, boolean gate, boolean active) {
        long key = ((long) x << 34) | ((z & 0x3FFFFFFL) << 8) | (y & 255);
        if (active) {
            Boolean previous = sources.put(key, gate);
            if (previous == null || previous != gate) markDirty();
        } else if (sources.remove(key, gate)) {
            markDirty();
        }
    }

    boolean covers(World world, double x, double z) {
        return clearance(world, x, z, 0) >= 0;
    }

    // Use the deepest live field at this position. A disabled gate contributes no protection.
    // Return -1 outside and stop scanning once the requested clearance has been reached.
    double clearance(World world, double x, double z, int cap) {
        double best = -1;
        for (Map.Entry<Long, Boolean> entry : sources.entrySet()) {
            long key = entry.getKey();
            int sx = (int) (key >> 34);
            int sz = (int) (key << 30 >> 38);
            double dx = x - (sx + 0.5);
            double dz = z - (sz + 0.5);
            int radius = entry.getValue() ? 1024 : 4096;
            double distanceSq = dx * dx + dz * dz;
            if (distanceSq > radius * radius) continue;
            if (entry.getValue() && !CoronaSavedData.powersAnchor(world, sx, (int) (key & 255), sz)) continue;
            if (distanceSq <= (radius - cap) * (radius - cap)) return cap;
            best = Math.max(best, radius - Math.sqrt(distanceSq));
        }
        return best;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        sources.clear();
        NBTTagList list = tag.getTagList("Sources", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            sources.put(entry.getLong("Pos"), entry.getBoolean("Gate"));
        }
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<Long, Boolean> entry : sources.entrySet()) {
            NBTTagCompound source = new NBTTagCompound();
            source.setLong("Pos", entry.getKey());
            source.setBoolean("Gate", entry.getValue());
            list.appendTag(source);
        }
        tag.setTag("Sources", list);
    }
}
