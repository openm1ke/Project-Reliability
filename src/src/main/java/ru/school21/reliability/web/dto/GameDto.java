package ru.school21.reliability.web.dto;

/** Public API model for a recommended game. */
public record GameDto(
    long id,
    String title,
    String genre,
    Integer releaseYear
) {
}
