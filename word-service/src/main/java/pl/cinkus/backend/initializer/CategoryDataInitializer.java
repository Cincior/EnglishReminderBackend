package pl.cinkus.backend.initializer;

import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.cinkus.backend.entity.Category;
import pl.cinkus.backend.repository.CategoryRepository;

import java.util.List;
import java.util.UUID;

@Component
@RequiredArgsConstructor
public class CategoryDataInitializer implements ApplicationRunner {
    private static final List<String> DEFAULT_CATEGORY_NAMES = List.of(
            "LEARNED",
            "NOT_LEARNED",
            "LEARN_LATER",
            "LEARN_NOW",
            "NATURE",
            "TRAVEL",
            "WORK",
            "TECHNICAL",
            "FAVORITES",
            "FOOD",
            "PEOPLE",
            "CULTURE",
            "HOME"
    );

    private final CategoryRepository categoryRepository;
    private final JdbcTemplate jdbcTemplate;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute(
                "CREATE UNIQUE INDEX IF NOT EXISTS uk_categories_default_name_ci "
                        + "ON categories (lower(name)) WHERE owner_id IS NULL"
        );
        jdbcTemplate.execute(
                "CREATE UNIQUE INDEX IF NOT EXISTS uk_categories_owner_name_ci "
                        + "ON categories (owner_id, lower(name)) WHERE owner_id IS NOT NULL"
        );

        for (String name : DEFAULT_CATEGORY_NAMES) {
            if (categoryRepository.findByOwnerIdIsNullAndNameIgnoreCase(name).isEmpty()) {
                categoryRepository.save(Category.builder()
                        .id(UUID.randomUUID())
                        .name(name)
                        .build());
            }
        }
        categoryRepository.flush();

        boolean hasLegacyCategoryColumn = legacyCategoryColumnExists();
        if (hasLegacyCategoryColumn) {
            jdbcTemplate.update("""
                    UPDATE word_data AS word
                    SET category_id = cat.id
                    FROM categories AS cat
                    WHERE word.category_id IS NULL
                      AND cat.owner_id IS NULL
                      AND lower(cat.name) = lower(COALESCE(word.category, 'NOT_LEARNED'))
                    """);

            Integer wordsWithoutCategory = jdbcTemplate.queryForObject(
                    "SELECT COUNT(*) FROM word_data WHERE category_id IS NULL",
                    Integer.class
            );
            if (wordsWithoutCategory != null && wordsWithoutCategory > 0) {
                throw new IllegalStateException(
                        "Could not migrate category data for " + wordsWithoutCategory + " word(s)"
                );
            }
            jdbcTemplate.execute("ALTER TABLE word_data DROP COLUMN category");
        } else {
            jdbcTemplate.update("""
                    UPDATE word_data
                    SET category_id = (
                        SELECT id FROM categories
                        WHERE owner_id IS NULL AND name = 'NOT_LEARNED'
                    )
                    WHERE category_id IS NULL
                    """);
        }

        jdbcTemplate.execute("ALTER TABLE word_data ALTER COLUMN category_id SET NOT NULL");
    }

    private boolean legacyCategoryColumnExists() {
        Integer columnCount = jdbcTemplate.queryForObject("""
                SELECT COUNT(*)
                FROM information_schema.columns
                WHERE table_schema = current_schema()
                  AND table_name = 'word_data'
                  AND column_name = 'category'
                """, Integer.class);
        return columnCount != null && columnCount > 0;
    }
}
