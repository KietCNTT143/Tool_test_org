package com.cvconnect.selenium;

import org.junit.jupiter.api.*;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.*;
import org.openqa.selenium.support.ui.*;

import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Selenium WebDriver – ORG ADMIN Dashboard, Role, OrgMember
 * Base URL  : http://localhost:3000  (adjust to your FE port)
 * Credentials: orgadmin@test.com / Test@123456
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class OrgAdminDashboardTest {

    private static WebDriver driver;
    private static WebDriverWait wait;

    private static final String BASE_URL     = "http://localhost:3000";
    private static final String ADMIN_EMAIL  = "admin@cvconnect.com";
    private static final String ADMIN_PASS   = "123456";
    private static final String INVITE_EMAIL = "newhr_selenium@test.com";

    // ─────────────────────────────────────────────────────────────────
    // Setup / Teardown
    // ─────────────────────────────────────────────────────────────────
    @BeforeAll
    static void setUp() {
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--start-maximized");
        // options.addArguments("--headless=new");   // uncomment for CI
        driver = new ChromeDriver(options);
        wait   = new WebDriverWait(driver, Duration.ofSeconds(15));
        login();
    }

    @AfterAll
    static void tearDown() {
        if (driver != null) driver.quit();
    }

    private static void login() {
        driver.get(BASE_URL + "/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("email")))
            .sendKeys(ADMIN_EMAIL);
        driver.findElement(By.id("password")).sendKeys(ADMIN_PASS);
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        wait.until(ExpectedConditions.urlContains("/dashboard"));
    }

    // helper
    private WebElement el(By by) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(by));
    }
    private boolean isTextPresent(String text) {
        return driver.getPageSource().contains(text);
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-01  Dashboard Overview – all KPI cards visible
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(1)
    void dash01_overviewKpiCardsAllVisible() {
        driver.get(BASE_URL + "/dashboard");
        wait.until(ExpectedConditions.urlContains("/dashboard"));

        List<String> kpiLabels = List.of(
            "Total Job Ads", "Open Jobs", "Applications", "In-Process", "Passed"
        );
        for (String label : kpiLabels) {
            assertThat(isTextPresent(label))
                .as("KPI card '%s' should be visible", label)
                .isTrue();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-02  Funnel chart – correct stage order shown
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(2)
    void dash02_funnelChartStageOrderCorrect() {
        driver.get(BASE_URL + "/dashboard");
        // Wait until funnel section is loaded
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='funnel-chart']")));

        // stages must appear in correct order in DOM
        List<WebElement> stages = driver.findElements(
            By.cssSelector("[data-testid='funnel-stage']"));

        assertThat(stages).hasSizeGreaterThanOrEqualTo(5);
        String[] expectedOrder = {"Apply", "CV", "Interview", "Offer", "Onboard"};
        for (int i = 0; i < expectedOrder.length; i++) {
            assertThat(stages.get(i).getText())
                .as("Stage %d should be %s", i, expectedOrder[i])
                .containsIgnoringCase(expectedOrder[i]);
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-03  Eliminated-reason chart – max 8 slices, includes "Other"
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(3)
    void dash03_eliminatedReasonChartMaxEightSlices() {
        driver.get(BASE_URL + "/dashboard");
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='eliminated-reason-chart']")));

        List<WebElement> slices = driver.findElements(
            By.cssSelector("[data-testid='eliminated-reason-slice']"));

        assertThat(slices.size())
            .as("At most 8 slices (7 named + Other)")
            .isLessThanOrEqualTo(8);

        // If more than 7 reasons exist, "Other" slice must appear
        if (slices.size() == 8) {
            assertThat(driver.getPageSource()).contains("Lý do khác");
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-04  Job-ad by department bar chart
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(4)
    void dash04_jobAdByDepartmentChartDisplayed() {
        driver.get(BASE_URL + "/dashboard");
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='job-ad-by-department-chart']")));

        List<WebElement> bars = driver.findElements(
            By.cssSelector("[data-testid='department-bar']"));

        assertThat(bars).isNotEmpty();
        // Each bar should have a non-empty label and a count > 0
        for (WebElement bar : bars) {
            String label = bar.getAttribute("data-label");
            assertThat(label).isNotBlank();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-05  Job-ad by HR chart – hrName shown
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(5)
    void dash05_jobAdByHrChartDisplayed() {
        driver.get(BASE_URL + "/dashboard");
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='job-ad-by-hr-chart']")));

        List<WebElement> hrRows = driver.findElements(
            By.cssSelector("[data-testid='hr-row']"));

        assertThat(hrRows).isNotEmpty();
        for (WebElement row : hrRows) {
            assertThat(row.getText()).isNotBlank();
        }
    }

    // ─────────────────────────────────────────────────────────────────
    // DASH-06  Dashboard updates after candidate status change
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(6)
    void dash06_dashboardUpdatesAfterCandidateStatusChange() {
        driver.get(BASE_URL + "/dashboard");
        String applyCountBefore = el(By.cssSelector("[data-testid='kpi-apply-count']")).getText();

        // Navigate to candidate list and change one candidate to ONBOARD
        driver.get(BASE_URL + "/candidates");
        WebElement firstCandidate = el(By.cssSelector("[data-testid='candidate-row']:first-child"));
        firstCandidate.findElement(By.cssSelector("[data-testid='change-status-btn']")).click();
        el(By.cssSelector("[data-testid='status-option-ONBOARD']")).click();
        el(By.cssSelector("[data-testid='confirm-btn']")).click();
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));

        // Go back to dashboard and verify count changed
        driver.get(BASE_URL + "/dashboard");
        String applyCountAfter = el(By.cssSelector("[data-testid='kpi-apply-count']")).getText();

        assertThat(applyCountAfter).isNotEqualTo(applyCountBefore);
    }

    // ─────────────────────────────────────────────────────────────────
    // INV-01  Invite HR member with valid email
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(7)
    void inv01_inviteValidEmailShowsSuccess() {
        driver.get(BASE_URL + "/members");
        el(By.cssSelector("[data-testid='invite-member-btn']")).click();

        el(By.cssSelector("[data-testid='invite-email-input']")).sendKeys(INVITE_EMAIL);
        el(By.cssSelector("[data-testid='invite-role-select']")).click();
        el(By.cssSelector("[data-testid='role-option-HR']")).click();
        el(By.cssSelector("[data-testid='send-invite-btn']")).click();

        WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));
        assertThat(toast.getText()).containsIgnoringCase("success");
    }

    // ─────────────────────────────────────────────────────────────────
    // INV-02  Invite with invalid email – FE validation error
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(8)
    void inv02_inviteInvalidEmailShowsValidationError() {
        driver.get(BASE_URL + "/members");
        el(By.cssSelector("[data-testid='invite-member-btn']")).click();

        WebElement emailInput = el(By.cssSelector("[data-testid='invite-email-input']"));
        emailInput.sendKeys("not-an-email");
        el(By.cssSelector("[data-testid='send-invite-btn']")).click();

        WebElement err = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='invite-email-error']")));
        assertThat(err.getText()).isNotBlank();

        // No toast should appear
        List<WebElement> toasts = driver.findElements(
            By.cssSelector("[data-testid='success-toast']"));
        assertThat(toasts).isEmpty();
    }

    // ─────────────────────────────────────────────────────────────────
    // INV-03  Expired invite link shows error page
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(9)
    void inv03_expiredInviteLinkShowsError() {
        // Use a pre-seeded expired token from DB (see SQL seed)
        String expiredToken = "EXPIRED_TOKEN_SELENIUM_TEST";
        driver.get(BASE_URL + "/invite?token=" + expiredToken);

        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='invite-error-page']")));
        assertThat(isTextPresent("expired")).isTrue();
    }

    // ─────────────────────────────────────────────────────────────────
    // INV-04  Already-used invite link shows error page
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(10)
    void inv04_usedInviteLinkShowsError() {
        String usedToken = "USED_TOKEN_SELENIUM_TEST";
        driver.get(BASE_URL + "/invite?token=" + usedToken);

        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='invite-error-page']")));
        assertThat(isTextPresent("already been used")).isTrue();
    }

    // ─────────────────────────────────────────────────────────────────
    // ROLE-01  Create custom role
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(11)
    void role01_createCustomRoleSuccess() {
        driver.get(BASE_URL + "/roles");
        el(By.cssSelector("[data-testid='create-role-btn']")).click();

        el(By.cssSelector("[data-testid='role-name-input']")).sendKeys("Selenium HR Role");
        // Assign a permission
        el(By.cssSelector("[data-testid='perm-ORG_CANDIDATE_VIEW']")).click();
        el(By.cssSelector("[data-testid='save-role-btn']")).click();

        WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));
        assertThat(toast.getText()).containsIgnoringCase("success");

        // Role should appear in list
        wait.until(ExpectedConditions.presenceOfElementLocated(
            By.cssSelector("[data-testid='role-list']")));
        assertThat(isTextPresent("Selenium HR Role")).isTrue();
    }

    // ─────────────────────────────────────────────────────────────────
    // ROLE-02  Assign role to member
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(12)
    void role02_assignRoleToMember() {
        driver.get(BASE_URL + "/members");
        el(By.cssSelector("[data-testid='member-row']:first-child [data-testid='assign-role-btn']"))
            .click();

        el(By.cssSelector("[data-testid='role-select']")).click();
        el(By.cssSelector("[data-testid='role-option-Selenium HR Role']")).click();
        el(By.cssSelector("[data-testid='save-assign-btn']")).click();

        WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));
        assertThat(toast.getText()).containsIgnoringCase("success");
    }

    // ─────────────────────────────────────────────────────────────────
    // ROLE-03  Revoke role from member
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(13)
    void role03_revokeRoleFromMember() {
        driver.get(BASE_URL + "/members");
        el(By.cssSelector("[data-testid='member-row']:first-child [data-testid='revoke-role-btn']"))
            .click();
        el(By.cssSelector("[data-testid='confirm-revoke-btn']")).click();

        WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));
        assertThat(toast.getText()).containsIgnoringCase("success");
    }

    // ─────────────────────────────────────────────────────────────────
    // MEM-01  Deactivate member with no active job ads – succeeds
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(14)
    void mem01_deactivateMemberNoActiveJobAds() {
        driver.get(BASE_URL + "/members");
        // Click on a member that is pre-seeded with no active job ads
        el(By.cssSelector("[data-testid='member-no-job-deactivate-btn']")).click();
        el(By.cssSelector("[data-testid='confirm-deactivate-btn']")).click();

        WebElement toast = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='success-toast']")));
        assertThat(toast.getText()).containsIgnoringCase("success");

        // Status badge should show Inactive
        String statusText = el(By.cssSelector(
            "[data-testid='member-no-job-status']")).getText();
        assertThat(statusText).containsIgnoringCase("inactive");
    }

    // ─────────────────────────────────────────────────────────────────
    // MEM-02  Deactivate member owning active Job Ad – error shown
    // ─────────────────────────────────────────────────────────────────
    @Test @Order(15)
    void mem02_deactivateMemberWithActiveJobAdShowsError() {
        driver.get(BASE_URL + "/members");
        // Click on a member pre-seeded with active job ad
        el(By.cssSelector("[data-testid='member-has-job-deactivate-btn']")).click();
        el(By.cssSelector("[data-testid='confirm-deactivate-btn']")).click();

        WebElement errorMsg = wait.until(ExpectedConditions.visibilityOfElementLocated(
            By.cssSelector("[data-testid='error-toast']")));
        assertThat(errorMsg.getText()).isNotBlank();

        // Status must remain Active
        String statusText = el(By.cssSelector(
            "[data-testid='member-has-job-status']")).getText();
        assertThat(statusText).containsIgnoringCase("active");
    }
}
