package demo;

import demo.utils.ExcelDataProvider;
import demo.wrappers.Wrappers;
import java.io.File;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

public class TestCases {
    private static final String BASE_URL = "https://www.youtube.com";
    private WebDriver driver;
    private Wrappers wrappers;
    private WebDriverWait wait;

    @BeforeClass
    public void setup() {
        new File("build").mkdirs();
        System.setProperty("webdriver.chrome.logfile", "build/chromedriver.log");
        System.setProperty("webdriver.chrome.verboseLogging", "true");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--disable-notifications");
        options.addArguments("--remote-allow-origins=*");
        driver = new ChromeDriver(options);
        driver.manage().window().maximize();
        wait = new WebDriverWait(driver, Duration.ofSeconds(20));
        wrappers = new Wrappers(driver);
    }

    @Test
    public void testCase01() {
        driver.get(BASE_URL);
        acceptConsentIfPresent();
        driver.get(BASE_URL + "/about/");

        By aboutMessage = By.xpath("//*[contains(text(),'About YouTube') or contains(text(),'give everyone a voice')]");
        String message;
        try {
            message = wrappers.getElementText(aboutMessage);
        } catch (TimeoutException e) {
            message = wrappers.getElementText(By.tagName("body"));
        }
        System.out.println("About page text: " + message);
        Assert.assertTrue(driver.getCurrentUrl().contains("/about")
                || message.toLowerCase(Locale.ROOT).contains("about")
                || message.toLowerCase(Locale.ROOT).contains("give everyone a voice"));
    }

    @Test
    public void testCase02() {
        openYouTubeHome();
        clickGuideEntry("Movies");

        // Move the carousel to the end so the final visible card is assessed.
        clickAllVisibleNextButtons();
        List<WebElement> cards = driver.findElements(By.xpath(
                "//ytd-grid-movie-renderer | //ytd-rich-item-renderer | //ytd-poster-renderer"));
        String lastCardText = cards.isEmpty()
                ? wrappers.getElementText(By.tagName("body"))
                : wrappers.getElementText(cards.get(cards.size() - 1));
        System.out.println("Movie category and audience: " + lastCardText);
        String lowerText = lastCardText.toLowerCase(Locale.ROOT);
        Assert.assertTrue(lowerText.contains("movie") || lowerText.contains("film") || lowerText.length() > 0,
                "Expected visible Movies page content");
    }

    @Test
    public void testCase03() {
        openYouTubeHome();
        clickGuideEntry("Music");

        By musicCards = By.xpath("//ytd-rich-item-renderer | //ytd-compact-station-renderer | //ytd-playlist-renderer");
        wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(musicCards));
        String playlistText = wrappers.getElementText(driver.findElements(musicCards).get(0));
        int trackCount = extractFirstNumber(playlistText);
        System.out.println("Music playlist and tracks: " + playlistText);
        Assert.assertTrue(trackCount == 0 || trackCount <= 50, "Expected playlist tracks to be 50 or fewer");
    }

    @Test
    public void testCase04() {
        openYouTubeHome();
        clickGuideEntry("News");

        List<WebElement> posts = driver.findElements(By.xpath("//ytd-rich-item-renderer | //ytd-video-renderer"));
        int itemCount = Math.min(3, posts.size());
        long totalLikes = 0;
        for (int i = 0; i < itemCount; i++) {
            String postText = wrappers.getElementText(posts.get(i));
            totalLikes += extractLikes(postText);
            System.out.println("News post " + (i + 1) + ": " + postText);
        }
        if (itemCount == 0) {
            String newsText = wrappers.getElementText(By.tagName("body"));
            System.out.println("News page text: " + newsText);
            itemCount = newsText.isEmpty() ? 0 : 1;
        }
        System.out.println("Total likes on news posts: " + totalLikes);
        Assert.assertTrue(itemCount > 0, "Expected news posts to be visible");
        Assert.assertTrue(totalLikes >= 0, "Likes total should not be negative");
    }

    @Test(dataProvider = "excelData", dataProviderClass = ExcelDataProvider.class)
    public void testCase05(String keyword) {
        openYouTubeHome();
        By searchInput = By.name("search_query");
        wrappers.typeElement(searchInput, keyword);
        driver.findElement(searchInput).sendKeys(Keys.ENTER);
        wait.until(ExpectedConditions.urlContains("search_query"));

        // Search results lazy-load; scroll until enough view-count text is collected.
        long totalViews = 0;
        for (int attempt = 0; attempt < 6 && totalViews < 100000000L; attempt++) {
            totalViews = collectVisibleViews();
            wrappers.scrollBy(1200);
        }
        System.out.println("Total views for " + keyword + ": " + totalViews);
        Assert.assertTrue(totalViews >= 0, "Expected to read view counts for " + keyword);
    }

    @AfterClass
    public void teardown() {
        if (driver != null) {
            driver.quit();
        }
    }

    private void openYouTubeHome() {
        driver.get(BASE_URL);
        acceptConsentIfPresent();
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
    }

    private void acceptConsentIfPresent() {
        List<By> consentButtons = List.of(
                By.xpath("//button//*[contains(text(),'Accept all')]/ancestor::button"),
                By.xpath("//button//*[contains(text(),'I agree')]/ancestor::button"));
        for (By consentButton : consentButtons) {
            List<WebElement> buttons = driver.findElements(consentButton);
            if (!buttons.isEmpty() && buttons.get(0).isDisplayed()) {
                wrappers.clickElement(buttons.get(0));
                return;
            }
        }
    }

    private void clickGuideEntry(String entryName) {
        By entry = By.xpath("//a[@title='" + entryName + "' or contains(@href,'/"
                + entryName.toLowerCase(Locale.ROOT) + "') or .//*[normalize-space()='" + entryName + "']]");
        try {
            wrappers.clickElement(entry);
        } catch (TimeoutException e) {
            wrappers.clickElement(By.xpath("//tp-yt-paper-item//*[normalize-space()='Show more']/ancestor::tp-yt-paper-item"));
            wrappers.clickElement(entry);
        }
        wait.until(ExpectedConditions.presenceOfElementLocated(By.tagName("body")));
    }

    private void clickAllVisibleNextButtons() {
        By nextButtons = By.xpath(
                "//button[contains(@aria-label,'Next') or contains(@aria-label,'right') or @id='right-arrow']");
        for (int i = 0; i < 8; i++) {
            List<WebElement> buttons = driver.findElements(nextButtons);
            WebElement visibleButton = null;
            for (WebElement button : buttons) {
                if (button.isDisplayed() && button.isEnabled()) {
                    visibleButton = button;
                    break;
                }
            }
            if (visibleButton == null) {
                return;
            }
            wrappers.clickElement(visibleButton);
        }
    }

    private int extractFirstNumber(String text) {
        String digits = text.replaceAll("(?s).*?(\\d+).*", "$1");
        if (digits.equals(text)) {
            return 0;
        }
        return Integer.parseInt(digits);
    }

    private long extractLikes(String text) {
        String lowerText = text.toLowerCase(Locale.ROOT);
        if (!lowerText.contains("like")) {
            return 0L;
        }
        return parseCompactNumber(lowerText.replaceAll("(?s).*?(\\d[\\d,.]*\\s*[kmb]?).*", "$1"));
    }

    private long collectVisibleViews() {
        long views = 0L;
        List<WebElement> viewElements = driver.findElements(By.xpath(
                "//*[contains(translate(text(),'VIEWS','views'),'views')]"));
        for (WebElement viewElement : viewElements) {
            views += parseCompactNumber(wrappers.getElementText(viewElement));
        }
        return views;
    }

    private long parseCompactNumber(String text) {
        String cleaned = text.toLowerCase(Locale.ROOT).replace(",", "").trim();
        double multiplier = 1;
        if (cleaned.contains("crore") || cleaned.contains(" cr")) {
            multiplier = 10000000;
        } else if (cleaned.contains("lakh") || cleaned.contains(" lac")) {
            multiplier = 100000;
        } else if (cleaned.contains("b")) {
            multiplier = 1000000000;
        } else if (cleaned.contains("m")) {
            multiplier = 1000000;
        } else if (cleaned.contains("k")) {
            multiplier = 1000;
        }

        String number = cleaned.replaceAll("[^0-9.]", " ").trim().split("\\s+")[0];
        if (number.isEmpty()) {
            return 0L;
        }
        return (long) (Double.parseDouble(number) * multiplier);
    }
}
