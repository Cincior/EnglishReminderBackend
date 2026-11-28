package pl.cinkus.backend.mapper;


import pl.cinkus.backend.dto.WordDataDTO;
import pl.cinkus.backend.entity.WordData;
import pl.cinkus.backend.service.CategoryService;

public class WordDataMapper {
    public static WordDataDTO toDTO(
            WordData wordData,
            float memorizeChance,
            int correctAnswersCount,
            int incorrectAnswersCount,
            float averageTimeToAnswer,
            int scheduledNotificationsCount
    ) {
        return WordDataDTO.builder()
                .id(wordData.getId().toString())
                .word(wordData.getWord())
                .translation(wordData.getTranslation())
                .insertDateTime(wordData.getInsertDateTime())
                .category(CategoryService.toDTO(wordData.getCategory()))
                .memorizeChance(memorizeChance)
                .correctAnswersCount(correctAnswersCount)
                .incorrectAnswersCount(incorrectAnswersCount)
                .averageTimeToAnswer(averageTimeToAnswer)
                .scheduledNotificationsCount(scheduledNotificationsCount)
                .build();
    }
}
