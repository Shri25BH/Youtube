package demo.wrappers;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class Wrappers {
    private final WebDriver driver;
    private final WebDriverWait wait;

    public Wrappers(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(15));
    }

    public void clickElementFromList(By locator, String text) {
        wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(locator));
        List<WebElement> elements = new ArrayList<>(driver.findElements(locator));
        for (WebElement element : elements) {
            String value = getElementText(element).trim();
            if (value.equalsIgnoreCase(text)) {
                clickElement(element);
                return;
            }
        }
        throw new RuntimeException("Element not found: " + text);
    }

    public void clickElement(By locator) {
        clickElement(wait.until(ExpectedConditions.elementToBeClickable(locator)));
    }

    public void clickElement(WebElement element) {
        try {
            wait.until(ExpectedConditions.elementToBeClickable(element)).click();
        } catch (Exception e) {
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
        }
    }

    public String getElementText(By locator) {
        return getElementText(wait.until(ExpectedConditions.visibilityOfElementLocated(locator)));
    }

    public String getElementText(WebElement element) {
        try {
            return element.getText();
        } catch (StaleElementReferenceException e) {
            return "";
        }
    }

    public void typeElement(By locator, String value) {
        WebElement element = wait.until(ExpectedConditions.elementToBeClickable(locator));
        element.clear();
        element.sendKeys(value);
    }

    public void scrollBy(int pixels) {
        ((JavascriptExecutor) driver).executeScript("window.scrollBy(0, arguments[0]);", pixels);
    }
}
