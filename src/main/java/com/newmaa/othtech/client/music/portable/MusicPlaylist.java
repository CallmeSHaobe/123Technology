package com.newmaa.othtech.client.music.portable;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

public final class MusicPlaylist {

    public List<String> queue = new ArrayList<>();
    public Set<String> favorites = new LinkedHashSet<>();
    public int mode;

    public String next(Collection<String> library, String current, int direction, boolean automatic) {
        List<String> list = new ArrayList<>(queue);
        list.retainAll(library);
        if (list.isEmpty()) list.addAll(library);
        if (list.isEmpty()) return null;
        if (mode == 1 && automatic && library.contains(current)) return current;
        int i = list.indexOf(current);
        if (i < 0) return list.get(direction < 0 ? list.size() - 1 : 0);
        if (mode == 3 && list.size() > 1) return list.get(
            (i + ThreadLocalRandom.current()
                .nextInt(1, list.size())) % list.size());
        if (automatic && mode == 0 && i == list.size() - 1) return null;
        return list.get(Math.floorMod(i + direction, list.size()));
    }
}
