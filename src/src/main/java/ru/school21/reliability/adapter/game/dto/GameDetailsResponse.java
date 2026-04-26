package ru.school21.reliability.adapter.game.dto;

/** External game service response with game details. */
public record GameDetailsResponse(
    long id,
    String title,
    String genre,
    Integer releaseYear
) {
}
