package com.newmaa.othtech.common.music.score;

public final class MusicMetadata {

    public final String title, author, originalAuthor, description, source;
    public final boolean autoSave;
    public final int autoSaveMinutes, timeSignature, minutesSpent, leftClicks, rightClicks, blocksAdded, blocksRemoved;

    public MusicMetadata(String title, String author, String originalAuthor, String description, boolean autoSave,
        int autoSaveMinutes, int timeSignature, int minutesSpent, int leftClicks, int rightClicks, int blocksAdded,
        int blocksRemoved, String source) {
        this.title = title;
        this.author = author;
        this.originalAuthor = originalAuthor;
        this.description = description;
        this.autoSave = autoSave;
        this.autoSaveMinutes = autoSaveMinutes;
        this.timeSignature = timeSignature;
        this.minutesSpent = minutesSpent;
        this.leftClicks = leftClicks;
        this.rightClicks = rightClicks;
        this.blocksAdded = blocksAdded;
        this.blocksRemoved = blocksRemoved;
        this.source = source;
    }
}
