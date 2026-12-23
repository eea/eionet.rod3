package eionet.rod.controller;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.context.junit4.SpringJUnit4ClassRunner;
import org.springframework.test.context.web.WebAppConfiguration;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/**
 * VG-022: text stored in an obligation title, description or instrument class name must reach the page as text,
 * never as markup. The pages are rendered for real (controller plus Thymeleaf template), and the stored values come
 * from {@code seed-vg022-xss.sql}: obligation 2 has an HTML title, obligation 1 is related to it, and an instrument
 * class has an HTML name.
 */
@RunWith(SpringJUnit4ClassRunner.class)
@WebAppConfiguration
@ContextConfiguration(locations = {"classpath:spring-mvc-config.xml",
        "classpath:spring-db-config.xml",
        "classpath:spring-security.xml"})
@Sql({"/seed-obligation-source.sql", "/seed-vg022-xss.sql"})
@Sql(scripts = "/seed-vg022-xss-cleanup.sql", executionPhase = Sql.ExecutionPhase.AFTER_TEST_METHOD)
public class ITObligationTitleXss {

    private static final String RAW_TAG = "<img src=x onerror";
    private static final String RAW_SCRIPT = "<script>alert(document.domain)";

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

    // ---- paths that were already escaped by the controller: guards ----

    @Test
    public void overviewShowsOwnTitleAndDescriptionAsText() throws Exception {
        String page = page("/obligations/2");

        assertNoMarkup(page);
        assertTrue("the title should be on the page as text", page.contains("&lt;img src=x onerror"));
    }

    @Test
    public void ordinaryTitleStillShownOnDeliveriesPage() throws Exception {
        String page = page("/countrydeliveries?actDetailsId=1&spatialId=1");

        assertTrue(page.contains("Fuel Quality Directive Article 7a"));
    }

    // ---- paths that printed the stored text without escaping ----

    @Test
    public void deliveriesPageShowsTitleAsText() throws Exception {
        assertNoMarkup(page("/countrydeliveries?actDetailsId=2&spatialId=1"));
    }

    @Test
    public void overviewShowsRelatedObligationTitleAsText() throws Exception {
        String page = page("/obligations/1");

        assertNoMarkup(page);
        assertTrue("the related title should be on the page as text", page.contains("&lt;img src=x onerror"));
    }

    @Test
    public void instrumentTreeShowsClassNameAsText() throws Exception {
        String page = page("/instruments?id=901");

        assertNoMarkup(page);
        assertTrue("the class name should be on the page as text", page.contains("&lt;img src=x onerror"));
    }

    // ---- helpers ----

    private String page(String url) throws Exception {
        return this.mockMvc.perform(get(url)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString();
    }

    private void assertNoMarkup(String page) {
        assertFalse("the stored title reached the page as markup", page.contains(RAW_TAG));
        assertFalse("the stored description reached the page as markup", page.contains(RAW_SCRIPT));
    }
}
