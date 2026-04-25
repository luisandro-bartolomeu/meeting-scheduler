package com.luisandro.MeetingScheduler;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class MeetingSchedulerApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullMeetingFlowWorksWithIdempotencyAndVisibility() throws Exception {
        String organizerToken = register("organizer@example.com", "Organizer User", "Password123!");
        String attendeeToken = register("attendee@example.com", "Attendee User", "Password123!");
        Long attendeeId = currentUser(attendeeToken).get("id").asLong();

        String adminToken = login("admin@meetings.local", "ChangeMe123!");
        Long roomId = createRoom(adminToken, "Apollo", "HQ", 6);

        OffsetDateTime start = OffsetDateTime.now().plusDays(1).truncatedTo(ChronoUnit.MINUTES);
        OffsetDateTime end = start.plusHours(1);
        String payload = """
                {
                  "title":"Architecture Sync",
                  "description":"Weekly planning",
                  "roomId":%d,
                  "startTime":"%s",
                  "endTime":"%s",
                  "participantIds":[%d]
                }
                """.formatted(roomId, start, end, attendeeId);

        MvcResult created = mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(organizerToken))
                        .header("Idempotency-Key", "meeting-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Architecture Sync"))
                .andExpect(jsonPath("$.participants[0].email").value("attendee@example.com"))
                .andReturn();

        mockMvc.perform(post("/api/bookings")
                        .header("Authorization", bearer(organizerToken))
                        .header("Idempotency-Key", "meeting-001")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Architecture Sync"));

        Long meetingId = objectMapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/bookings")
                        .header("Authorization", bearer(attendeeToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(meetingId));

        String updatePayload = """
                {
                  "title":"Architecture Sync Extended",
                  "description":"Weekly planning and decisions",
                  "roomId":%d,
                  "startTime":"%s",
                  "endTime":"%s",
                  "participantIds":[%d]
                }
                """.formatted(roomId, start, end.plusHours(1), attendeeId);

        mockMvc.perform(put("/api/bookings/{id}", meetingId)
                        .header("Authorization", bearer(organizerToken))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Architecture Sync Extended"));
    }

    private String register(String email, String fullName, String password) throws Exception {
        String payload = """
                {
                  "email":"%s",
                  "fullName":"%s",
                  "password":"%s"
                }
                """.formatted(email, fullName, password);
        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private String login(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"%s"}
                                """.formatted(email, password)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }

    private JsonNode currentUser(String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", bearer(token)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString());
    }

    private Long createRoom(String adminToken, String name, String location, int capacity) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/rooms")
                        .header("Authorization", bearer(adminToken))
                        .header("Idempotency-Key", "room-" + name)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","location":"%s","capacity":%d,"resources":"TV"}
                                """.formatted(name, location, capacity)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
