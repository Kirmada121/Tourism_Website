package com.tourism;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.stream.StreamSupport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("demo")
@Transactional
class TourismApplicationTests {
    @Autowired MockMvc web;
    @Autowired ObjectMapper json;

    @Test
    void servesTheDashboardAndSampleNetwork() throws Exception {
        web.perform(get("/")).andExpect(status().isOk()).andExpect(forwardedUrl("index.html"));
        web.perform(get("/index.html")).andExpect(status().isOk()).andExpect(content().string(containsString("Route schematic")));
        web.perform(get("/api/locations")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(10));
        web.perform(get("/api/roads")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(24));
    }

    @Test
    void comparesTrafficAwareWithDistanceOnly() throws Exception {
        String sample = """
                {"source":"Gateway","destination":"Hotel","vehicleType":"%s"}
                """;
        web.perform(post("/api/route").contentType(MediaType.APPLICATION_JSON).content(sample.formatted("NORMAL")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.pathFound").value(true))
                .andExpect(jsonPath("$.distanceKm").value(17)).andExpect(jsonPath("$.totalCost").value(26));
        web.perform(post("/api/route").contentType(MediaType.APPLICATION_JSON).content(sample.formatted("EMERGENCY")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.path.length()").value(2))
                .andExpect(jsonPath("$.distanceKm").value(12)).andExpect(jsonPath("$.totalCost").value(12));
    }

    @Test
    void rejectsMissingTrafficFieldsAndSameLandmark() throws Exception {
        web.perform(put("/api/traffic").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.success").value(false));
        web.perform(post("/api/route").contentType(MediaType.APPLICATION_JSON)
                .content("{\"source\":\"Gateway\",\"destination\":\"Gateway\",\"vehicleType\":\"NORMAL\"}"))
                .andExpect(status().isUnprocessableEntity()).andExpect(jsonPath("$.pathFound").value(false));
    }

    @Test
    void updatesTrafficAndAllocatesExactlySixtySeconds() throws Exception {
        web.perform(put("/api/traffic").contentType(MediaType.APPLICATION_JSON).content("{\"roadId\":1,\"trafficLevel\":3}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.success").value(true));
        var result = web.perform(get("/api/signals")).andExpect(status().isOk()).andReturn();
        JsonNode values = json.readTree(result.getResponse().getContentAsString());
        assertThat(StreamSupport.stream(values.spliterator(), false).mapToInt(x -> x.get("greenTimeSeconds").asInt()).sum()).isEqualTo(60);
    }

    @Test
    void simulationUpdatesDistinctRoads() throws Exception {
        var response = web.perform(post("/api/simulate")).andExpect(status().isOk()).andReturn();
        JsonNode updates = json.readTree(response.getResponse().getContentAsString()).get("updates");
        var ids = new HashSet<String>();
        updates.forEach(x -> ids.add(x.asText().split(" ")[1]));
        assertThat(ids).hasSize(3);
    }
}
