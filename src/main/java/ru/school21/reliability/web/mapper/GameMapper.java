package ru.school21.reliability.web.mapper;

import org.springframework.stereotype.Component;
import ru.school21.reliability.adapter.game.dto.GameDetailsResponse;
import ru.school21.reliability.web.dto.GameDto;

/** Mapper for game service DTOs to API DTOs. */
@Component
public class GameMapper {

  public GameDto toDto(GameDetailsResponse game) {
    return new GameDto(game.id(), game.title(), game.genre(), game.releaseYear());
  }
}
