package com.melodia.admin.dto;

/** One line of the most-played list. */
public record TopTrack(long trackId, String title, String artistName, long plays) {
}
