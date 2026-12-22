package edu.sst.peertutoringexchange;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PeerTutoringExchangeApiTests {

    @Autowired
    MockMvc mvc;

    private long createProfile(String email, String tag) throws Exception {
        String body = """
                {"name":"Asha Rao","email":"%s","bio":"Teaches Java to beginners","tags":["%s"]}
                """.formatted(email, tag);
        String json = mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private long createOffer(long ownerId, String tag) throws Exception {
        String body = """
                {"title":"Java collections practice","description":"Beginner exercises on lists and maps",
                 "tags":["%s"],"ownerId":%d}
                """.formatted(tag, ownerId);
        String json = mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private static String uniqueEmail() {
        return "t-" + UUID.randomUUID() + "@example.test";
    }

    private static String uniqueTag() {
        return "tag" + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    void sampleWalkthrough() throws Exception {
        String profileTag = uniqueTag();
        String offerTag = uniqueTag();
        long ownerId = createProfile(uniqueEmail(), profileTag);
        long offerId = createOffer(ownerId, offerTag);

        mvc.perform(get("/api/profiles/search").param("tag", profileTag.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(ownerId))
                .andExpect(jsonPath("$[0].bio").value("Teaches Java to beginners"));

        mvc.perform(get("/api/listings/search").param("tag", offerTag.toUpperCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].ownerId").value(ownerId));

        mvc.perform(get("/api/listings/by-owner/{id}", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].id").value(offerId))
                .andExpect(jsonPath("$[0].title").value("Java collections practice"))
                .andExpect(jsonPath("$[0].ownerName").value("Asha Rao"));
    }

    @Test
    void readsReturnDtoFields() throws Exception {
        long id = createProfile(uniqueEmail(), "java");
        mvc.perform(get("/api/profiles/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.tags", contains("java")))
                .andExpect(jsonPath("$.offers").doesNotExist());
        mvc.perform(get("/api/profiles")).andExpect(status().isOk());
        mvc.perform(get("/api/listings")).andExpect(status().isOk());
    }

    @Test
    void putReplacesFullStateAndKeepsId() throws Exception {
        long id = createProfile(uniqueEmail(), "java");
        String email = uniqueEmail();
        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha R.\",\"email\":\"" + email + "\",\"tags\":[\"Python\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Asha R."))
                .andExpect(jsonPath("$.bio").doesNotExist())
                .andExpect(jsonPath("$.tags", contains("python")));

        mvc.perform(put("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Asha R.\",\"email\":\"" + email + "\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchChangesOnlySuppliedFieldsAndIgnoresExplicitNull() throws Exception {
        long id = createProfile(uniqueEmail(), "java");
        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"bio\":\"Teaches Java and DSA\",\"name\":null}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bio").value("Teaches Java and DSA"))
                .andExpect(jsonPath("$.name").value("Asha Rao"))
                .andExpect(jsonPath("$.tags", contains("java")));

        long offerId = createOffer(id, "collections");
        mvc.perform(patch("/api/listings/{id}", offerId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Java collections drills\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java collections drills"))
                .andExpect(jsonPath("$.description").value("Beginner exercises on lists and maps"))
                .andExpect(jsonPath("$.ownerId").value(id));

        mvc.perform(patch("/api/profiles/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void searchWithNoMatchesReturnsEmptyArray() throws Exception {
        mvc.perform(get("/api/profiles/search").param("tag", "no-such-tag"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(get("/api/listings/search").param("tag", "no-such-tag"))
                .andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void tagSearchMatchesWholeTagOnly() throws Exception {
        String tag = uniqueTag();
        createProfile(uniqueEmail(), tag);
        mvc.perform(get("/api/profiles/search").param("tag", tag.substring(0, 5)))
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void invalidInputReturns400() throws Exception {
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"not-an-email\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"description\":\"y\"}"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/search").param("tag", " "))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/profiles/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void missingRecordsReturn404() throws Exception {
        mvc.perform(get("/api/profiles/{id}", 999999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/{id}", 999999)).andExpect(status().isNotFound());
        mvc.perform(get("/api/listings/by-owner/{id}", 999999)).andExpect(status().isNotFound());
        mvc.perform(post("/api/listings").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"x\",\"description\":\"y\",\"ownerId\":999999}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmailReturns409IgnoringCase() throws Exception {
        String email = uniqueEmail();
        createProfile(email, "java");
        mvc.perform(post("/api/profiles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Other\",\"email\":\"" + email.toUpperCase() + "\"}"))
                .andExpect(status().isConflict());

        long other = createProfile(uniqueEmail(), "java");
        mvc.perform(patch("/api/profiles/{id}", other).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isConflict());
    }
}
