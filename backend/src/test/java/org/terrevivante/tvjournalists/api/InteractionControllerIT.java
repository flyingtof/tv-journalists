package org.terrevivante.tvjournalists.api;

import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.terrevivante.tvjournalists.AbstractIntegrationTest;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.ActivityEntity;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.InteractionLogEntity;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.JournalistEntity;
import org.terrevivante.tvjournalists.infrastructure.persistence.entity.MediaEntity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import jakarta.persistence.EntityManager;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@AutoConfigureMockMvc
@Transactional
@SuppressWarnings("SpringJavaInjectionPointsAutowiringInspection")
class InteractionControllerIT extends AbstractIntegrationTest {

    private static final String STABLE_PAST_DATE = "2000-03-29";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager entityManager;

    @Test
    @WithMockUser(username = "admin")
    void shouldReturn409WhenActivityBelongsToAnotherJournalist() throws Exception {
        MediaEntity media = new MediaEntity();
        media.setName("Some TV Channel");
        media.setType(org.terrevivante.tvjournalists.domain.model.MediaType.TV);
        entityManager.persist(media);

        JournalistEntity owner = new JournalistEntity("Jane", "Smith");
        entityManager.persist(owner);

        ActivityEntity activity = new ActivityEntity();
        activity.setJournalist(owner);
        activity.setMedia(media);
        entityManager.persist(activity);

        JournalistEntity other = new JournalistEntity("Bob", "Jones");
        entityManager.persist(other);

        entityManager.flush();

        String body = """
            {
                "date": "%s",
                "description": "Conference",
                "activityId": "%s"
            }
            """.formatted(STABLE_PAST_DATE, activity.getId());

        mockMvc.perform(post("/api/v1/journalists/" + other.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isConflict());
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldReturn400WhenInteractionDescriptionIsBlank() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();

        String body = """
            {
                "date": "%s",
                "description": ""
            }
            """.formatted(STABLE_PAST_DATE);

        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed"))
            .andExpect(jsonPath("$.errors.length()").value(1))
            .andExpect(jsonPath("$.errors[0].field").value("description"))
            .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldReturn400WhenInteractionDescriptionIsWhitespace() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();

        String body = """
            {
                "date": "%s",
                "description": "   "
            }
            """.formatted(STABLE_PAST_DATE);

        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed"))
            .andExpect(jsonPath("$.errors.length()").value(1))
            .andExpect(jsonPath("$.errors[0].field").value("description"))
            .andExpect(jsonPath("$.errors[0].message").value("must not be blank"));
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldReturn400WhenInteractionDateIsInFuture() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();

        String body = """
            {
                "date": "2099-01-01",
                "description": "Future event"
            }
            """;

        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed"))
            .andExpect(jsonPath("$.errors.length()").value(1))
            .andExpect(jsonPath("$.errors[0].field").value("date"))
            .andExpect(jsonPath("$.errors[0].message").value("must be a date in the past or in the present"));
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldReturnValidationErrorsSortedByFieldName() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();

        String body = """
            {
                "date": "2099-01-01",
                "description": ""
            }
            """;

        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.message").value("Validation failed"))
            .andExpect(jsonPath("$.errors.length()").value(2))
            .andExpect(jsonPath("$.errors[0].field").value("date"))
            .andExpect(jsonPath("$.errors[1].field").value("description"));
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldLogInteraction() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();

        String interactionJson = """
            {
                "date": "%s",
                "description": "Met at conference"
            }
            """.formatted(STABLE_PAST_DATE);

        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content(interactionJson))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.id").isNotEmpty())
            .andExpect(jsonPath("$.date").value(STABLE_PAST_DATE))
            .andExpect(jsonPath("$.description").value("Met at conference"))
            .andExpect(jsonPath("$.activityId").value((Object) null));
    }

    @Test
    @WithMockUser(username = "admin")
    void shouldListInteractionsWithAuthorMostRecentFirst() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        entityManager.persist(journalist);
        entityManager.flush();
        logInteraction(journalist, "2000-01-01", "First contact");
        logInteraction(journalist, "2002-01-01", "Latest contact");
        logInteraction(journalist, "2001-01-01", "Second contact");

        mockMvc.perform(get("/api/v1/journalists/" + journalist.getId() + "/interactions"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].id").isNotEmpty())
            .andExpect(jsonPath("$[0].date").value("2002-01-01"))
            .andExpect(jsonPath("$[0].description").value("Latest contact"))
            .andExpect(jsonPath("$[0].createdBy").value("admin"))
            .andExpect(jsonPath("$[0].createdAt").isNotEmpty())
            .andExpect(jsonPath("$[1].description").value("Second contact"))
            .andExpect(jsonPath("$[2].description").value("First contact"));
    }

    @Test
    @WithMockUser
    void shouldListOnlyInteractionsOfTheJournalistIncludingThoseWithoutAuthor() throws Exception {
        JournalistEntity journalist = new JournalistEntity("John", "Doe");
        JournalistEntity other = new JournalistEntity("Jane", "Smith");
        entityManager.persist(journalist);
        entityManager.persist(other);
        persistInteractionWithoutAuthor(journalist, "Legacy contact");
        persistInteractionWithoutAuthor(other, "Unrelated contact");
        entityManager.flush();

        mockMvc.perform(get("/api/v1/journalists/" + journalist.getId() + "/interactions"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1))
            .andExpect(jsonPath("$[0].description").value("Legacy contact"))
            .andExpect(jsonPath("$[0].createdBy").value((Object) null));
    }

    @Test
    @WithMockUser
    void shouldReturn404WhenListingInteractionsOfUnknownJournalist() throws Exception {
        mockMvc.perform(get("/api/v1/journalists/" + UUID.randomUUID() + "/interactions"))
            .andExpect(status().isNotFound());
    }

    @Test
    void shouldNotListInteractionsWhenAnonymous() throws Exception {
        mockMvc.perform(get("/api/v1/journalists/" + UUID.randomUUID() + "/interactions"))
            .andExpect(status().isUnauthorized());
    }

    private void logInteraction(JournalistEntity journalist, String date, String description) throws Exception {
        mockMvc.perform(post("/api/v1/journalists/" + journalist.getId() + "/interactions")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"date": "%s", "description": "%s"}
                    """.formatted(date, description)))
            .andExpect(status().isCreated());
    }

    private void persistInteractionWithoutAuthor(JournalistEntity journalist, String description) {
        InteractionLogEntity interaction = new InteractionLogEntity();
        interaction.setJournalistId(journalist.getId());
        interaction.setDate(LocalDate.parse(STABLE_PAST_DATE));
        interaction.setDescription(description);
        entityManager.persist(interaction);
    }
}
