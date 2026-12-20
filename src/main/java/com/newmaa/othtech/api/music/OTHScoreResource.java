package com.newmaa.othtech.api.music;

import java.util.Objects;

/** A logical resource name, never a filesystem path. */
public final class OTHScoreResource {

    public final String domain, path;

    private OTHScoreResource(String domain, String path) {
        this.domain = domain;
        this.path = path;
    }

    public static OTHScoreResource of(String id) {
        if (id == null || id.length() > 256 || !id.matches("[a-z0-9_-][a-z0-9_.-]*:[a-z0-9_./-]+") || id.contains(".."))
            throw new IllegalArgumentException("Invalid score ID: " + id);
        int colon = id.indexOf(':');
        String path = id.substring(colon + 1);
        for (String part : path.split("/", -1)) {
            if (part.isEmpty() || part.equals(".")) throw new IllegalArgumentException("Invalid score path: " + id);
        }
        return new OTHScoreResource(id.substring(0, colon), path);
    }

    @Override
    public boolean equals(Object value) {
        if (!(value instanceof OTHScoreResource)) return false;
        OTHScoreResource other = (OTHScoreResource) value;
        return domain.equals(other.domain) && path.equals(other.path);
    }

    @Override
    public int hashCode() {
        return Objects.hash(domain, path);
    }

    @Override
    public String toString() {
        return domain + ":" + path;
    }
}
