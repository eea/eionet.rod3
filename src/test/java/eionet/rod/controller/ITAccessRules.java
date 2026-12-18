package eionet.rod.controller;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

/**
 * The access rules of spring-security.xml must hold for every spelling of an address that Spring MVC
 * serves. Spring MVC serves a page also when its address has a slash at the end, e.g.
 * /clients/delete/1/, so each protected address is tried here in both spellings.
 */
@RunWith(SpringJUnit4ClassRunner.class)
@WebAppConfiguration
@ContextConfiguration(locations = {"classpath:spring-mvc-config.xml",
        "classpath:spring-db-config.xml",
        "classpath:spring-security.xml"})
public class ITAccessRules {

    /** Pages that only a logged-in user may open. */
    private static final String[] PROTECTED_PAGES = {
        "/clients/add", "/clients/add/",
        "/clients/1/edit", "/clients/1/edit/",
        "/clients/delete/1", "/clients/delete/1/",
        "/obligations/add/1", "/obligations/add/1/",
        "/obligations/1/edit", "/obligations/1/edit/",
        "/obligations/delete/1", "/obligations/delete/1/",
        "/instruments/add", "/instruments/add/",
        "/instruments/edit", "/instruments/edit/",
        "/harvester", "/harvester/", "/harvester/view", "/harvester/view/",
        "/subscribe", "/subscribe/", "/subscribe/view", "/subscribe/view/",
        "/users", "/users/"
    };

    /** Addresses that change data when a form is posted to them. */
    private static final String[] PROTECTED_ACTIONS = {
        "/clients/add", "/clients/add/",
        "/clients/1/edit", "/clients/1/edit/",
        "/clients/delete", "/clients/delete/",
        "/obligations/add", "/obligations/add/",
        "/obligations/edit", "/obligations/edit/",
        "/obligations/delete", "/obligations/delete/",
        "/instruments/add", "/instruments/add/",
        "/instruments/edit", "/instruments/edit/",
        "/instruments/delete", "/instruments/delete/",
        "/harvester", "/harvester/",
        "/subscribe", "/subscribe/",
        "/users/edit", "/users/edit/"
    };

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private FilterChainProxy springSecurityFilterChain;

    private MockMvc mockMvc;

    @Before
    public void setUp() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(this.wac)
                .addFilters(this.springSecurityFilterChain)
                .build();
    }

    /**
     * A visitor who is not logged in is sent to the login, and no controller runs.
     */
    @Test
    public void visitorIsSentToLogin() throws Exception {
        for (String page : PROTECTED_PAGES) {
            assertStopped(302, "GET " + page, this.mockMvc.perform(get(page)).andReturn());
        }
        for (String action : PROTECTED_ACTIONS) {
            assertStopped(302, "POST " + action, this.mockMvc.perform(post(action).with(csrf())).andReturn());
        }
    }

    /**
     * Deleting obligations and legal instruments is for administrators, an editor is refused.
     */
    @Test
    public void editorIsRefusedAdminActions() throws Exception {
        for (String page : new String[] {"/obligations/delete/1", "/obligations/delete/1/", "/users", "/users/"}) {
            assertStopped(403, "GET " + page,
                    this.mockMvc.perform(get(page).with(user("editor").roles("EDITOR"))).andReturn());
        }
        for (String action : new String[] {"/obligations/delete", "/obligations/delete/",
            "/instruments/delete", "/instruments/delete/"}) {
            assertStopped(403, "POST " + action,
                    this.mockMvc.perform(post(action).with(csrf()).with(user("editor").roles("EDITOR"))).andReturn());
        }
    }

    /**
     * The rules do not lock out the editor: the same pages open for an editor, in both spellings.
     */
    @Test
    public void editorStillGetsIn() throws Exception {
        for (String page : new String[] {"/clients/add", "/clients/add/", "/harvester", "/harvester/view"}) {
            MvcResult result = this.mockMvc.perform(get(page).with(user("editor").roles("EDITOR"))).andReturn();
            assertEquals("GET " + page, 200, result.getResponse().getStatus());
            assertNotNull("GET " + page + " did not reach its controller", result.getHandler());
        }
    }

    private static void assertStopped(int expectedStatus, String request, MvcResult result) {
        assertNull(request + " reached a controller", result.getHandler());
        assertEquals(request, expectedStatus, result.getResponse().getStatus());
    }
}
