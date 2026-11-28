package me.giobyte8.galleries.admin.controllers;

import me.giobyte8.galleries.admin.services.ScanRequestsService;
import me.giobyte8.galleries.persistence.models.Directory;
import me.giobyte8.galleries.persistence.models.ScanStats;
import me.giobyte8.galleries.persistence.models.ScanStatus;
import me.giobyte8.galleries.persistence.repositories.DirectoryRepository;
import me.giobyte8.galleries.persistence.repositories.ScanStatsRepository;
import me.giobyte8.galleries.scanner.BaseIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDateTime;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.webAppContextSetup;

@WebAppConfiguration
class ScanRefreshAdminTest extends BaseIntegrationTest {
    @Autowired private WebApplicationContext context;
    @Autowired private DirectoryRepository directories;
    @Autowired private ScanStatsRepository stats;
    @MockitoBean private ScanRequestsService requests;
    private MockMvc mvc;

    @BeforeEach
    void setUp() {
        mvc = webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void refreshActionUsesRefreshRequestAndAppearsInGallery() throws Exception {
        var directory = directories.save(
                Directory.builder().path("photos").build());
        when(requests.triggerScan(directory.getId(), true))
                .thenReturn(ScanRequestsService.TriggerResult.QUEUED);

        mvc.perform(get("/admin/fragments/galleries-table")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString(
                        "trigger-scan-refresh-meta")))
                .andExpect(content().string(containsString(
                        "Scan &amp; refresh metadata")));
        mvc.perform(post("/admin/fragments/directories/{id}/"
                        + "trigger-scan-refresh-meta",
                        directory.getId())
                        .with(user("admin").roles("ADMIN")).with(csrf()))
                .andExpect(status().isOk());
        verify(requests).triggerScan(directory.getId(), true);
    }

    @Test
    void refreshActionRequiresCsrf() throws Exception {
        mvc.perform(post("/admin/fragments/directories/{id}/"
                        + "trigger-scan-refresh-meta",
                        UUID.randomUUID())
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/login?error=forbidden"));
    }

    @Test
    void refreshedCountAppearsOnlyWhenPositive() throws Exception {
        stats.save(ScanStats.builder().scanRequestId(UUID.randomUUID())
                .path("photos").status(ScanStatus.COMPLETED)
                .startedAt(LocalDateTime.now())
                .imgRefreshedMetadata(0L).build());
        mvc.perform(get("/admin/fragments/scans-table")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(
                        not(containsString("Refreshed meta"))));

        stats.save(ScanStats.builder().scanRequestId(UUID.randomUUID())
                .path("other").status(ScanStatus.COMPLETED)
                .startedAt(LocalDateTime.now())
                .imgRefreshedMetadata(2L).build());
        mvc.perform(get("/admin/fragments/scans-table")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Refreshed meta")));
    }
}
