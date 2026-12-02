// End-to-end integration tests for auth, recovery, org isolation, invites, and role guards.
package com.awamoney.api;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
    "app.auth.expose-local-recovery-token=true",
    "app.invitations.expose-local-invite-token=true"
})
class IdentityAndOrganizationsIT {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
            .apply(springSecurity())
            .build();
    }

    @Test
    void registrationLoginCookieAndAccountRecoveryLifecycle() throws Exception {
        String email = "alice-" + UUID.randomUUID() + "@example.com";

        MvcResult regResult = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","fullName":"Alice Tester","password":"Password123!"}
                    """.formatted(email)))
            .andExpect(status().isCreated())
            .andExpect(cookie().httpOnly("awamoney_session", true))
            .andExpect(jsonPath("$.user.email").value(email))
            .andExpect(jsonPath("$.accessToken").isNotEmpty())
            .andReturn();

        Cookie sessionCookie = regResult.getResponse().getCookie("awamoney_session");
        assertThat(sessionCookie).isNotNull();

        // Duplicate registration (different casing) fails with 409
        mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","fullName":"Alice Duplicate","password":"Password123!"}
                    """.formatted(email.toUpperCase())))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.code").value("EMAIL_ALREADY_REGISTERED"));

        // Cookie authentication works on /me
        mockMvc.perform(get("/api/v1/auth/me").cookie(sessionCookie))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.email").value(email));

        // Request and confirm password reset
        MvcResult resetReq = mockMvc.perform(post("/api/v1/auth/password-reset/request")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accepted").value(true))
            .andExpect(jsonPath("$.localRecoveryToken").isNotEmpty())
            .andReturn();

        String resetToken = objectMapper.readTree(resetReq.getResponse().getContentAsString())
            .get("localRecoveryToken").asText();

        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"token":"%s","newPassword":"NewPassword456!"}
                    """.formatted(resetToken)))
            .andExpect(status().isOk());

        // Single-use reset token cannot be reused
        mockMvc.perform(post("/api/v1/auth/password-reset/confirm")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"token":"%s","newPassword":"AnotherPassword789!"}
                    """.formatted(resetToken)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("RESET_TOKEN_ALREADY_USED"));

        // Old password fails, new password succeeds
        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"Password123!"}
                    """.formatted(email)))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"));

        mockMvc.perform(post("/api/v1/auth/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","password":"NewPassword456!"}
                    """.formatted(email)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }

    @Test
    void organizationIsolationInvitationsAndPrivilegeEscalationGuards() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String aliceEmail = "alice-" + suffix + "@example.com";
        String bobEmail = "bob-" + suffix + "@example.com";
        String charlieEmail = "charlie-" + suffix + "@example.com";

        String aliceToken = registerAndGetToken(aliceEmail, "Alice Owner");
        String bobToken = registerAndGetToken(bobEmail, "Bob Admin");
        String charlieToken = registerAndGetToken(charlieEmail, "Charlie Outsider");

        // Alice creates an organization and becomes OWNER
        MvcResult createOrgRes = mockMvc.perform(post("/api/v1/organizations")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Awa Alumni %s","description":"Class dues","defaultCurrency":"ngn"}
                    """.formatted(suffix)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.defaultCurrency").value("NGN"))
            .andExpect(jsonPath("$.currentUserRole").value("OWNER"))
            .andReturn();

        String orgId = objectMapper.readTree(createOrgRes.getResponse().getContentAsString())
            .get("organizationId").asText();

        // Bob is not a member yet -> isolated (empty list, 403 on direct access)
        mockMvc.perform(get("/api/v1/organizations")
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(0));

        mockMvc.perform(get("/api/v1/organizations/" + orgId)
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.code").value("FORBIDDEN"));

        mockMvc.perform(patch("/api/v1/organizations/" + orgId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"name":"Hijacked Name"}
                    """))
            .andExpect(status().isForbidden());

        // Alice invites Bob as ADMIN
        MvcResult inviteRes = mockMvc.perform(post("/api/v1/organizations/" + orgId + "/invites")
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","role":"ADMIN"}
                    """.formatted(bobEmail)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.localInviteToken").isNotEmpty())
            .andReturn();

        String inviteToken = objectMapper.readTree(inviteRes.getResponse().getContentAsString())
            .get("localInviteToken").asText();

        // Charlie cannot accept Bob's invitation
        mockMvc.perform(post("/api/v1/invitations/accept")
                .header("Authorization", "Bearer " + charlieToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"token":"%s"}
                    """.formatted(inviteToken)))
            .andExpect(status().isForbidden());

        // Bob accepts his invitation and gains ADMIN access
        MvcResult acceptRes = mockMvc.perform(post("/api/v1/invitations/accept")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"token":"%s"}
                    """.formatted(inviteToken)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"))
            .andExpect(jsonPath("$.status").value("ACTIVE"))
            .andReturn();

        String bobMembershipId = objectMapper.readTree(acceptRes.getResponse().getContentAsString())
            .get("membershipId").asText();

        // Fetch members list to get Alice's membershipId
        MvcResult membersRes = mockMvc.perform(get("/api/v1/organizations/" + orgId + "/members")
                .header("Authorization", "Bearer " + bobToken))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2))
            .andReturn();

        JsonNode membersJson = objectMapper.readTree(membersRes.getResponse().getContentAsString());
        String aliceMembershipId = membersJson.get(0).get("email").asText().equals(aliceEmail)
            ? membersJson.get(0).get("membershipId").asText()
            : membersJson.get(1).get("membershipId").asText();

        // ADMIN Bob cannot demote OWNER Alice or self-promote to OWNER
        mockMvc.perform(patch("/api/v1/memberships/" + aliceMembershipId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"MEMBER"}
                    """))
            .andExpect(status().isForbidden());

        mockMvc.perform(patch("/api/v1/memberships/" + bobMembershipId)
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"OWNER"}
                    """))
            .andExpect(status().isForbidden());

        // ADMIN Bob cannot invite someone as OWNER
        mockMvc.perform(post("/api/v1/organizations/" + orgId + "/invites")
                .header("Authorization", "Bearer " + bobToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","role":"OWNER"}
                    """.formatted(charlieEmail)))
            .andExpect(status().isForbidden());

        // Sole OWNER Alice cannot demote herself
        mockMvc.perform(patch("/api/v1/memberships/" + aliceMembershipId)
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"ADMIN"}
                    """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("LAST_OWNER_REQUIRED"));

        // Alice promotes Bob to OWNER, then can safely step down to ADMIN
        mockMvc.perform(patch("/api/v1/memberships/" + bobMembershipId)
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"OWNER"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("OWNER"));

        mockMvc.perform(patch("/api/v1/memberships/" + aliceMembershipId)
                .header("Authorization", "Bearer " + aliceToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"role":"ADMIN"}
                    """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    private String registerAndGetToken(String email, String fullName) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"email":"%s","fullName":"%s","password":"Password123!"}
                    """.formatted(email, fullName)))
            .andExpect(status().isCreated())
            .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("accessToken").asText();
    }
}
