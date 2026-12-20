
package testcases;

import java.io.IOException;
import java.net.URI;
import java.time.Duration;
import java.util.HashMap;
import java.util.Locale;
import java.util.Properties;

import org.apache.commons.lang3.RandomStringUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.openqa.selenium.MutableCapabilities;
import org.openqa.selenium.WebDriver;

import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;

import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;

import org.openqa.selenium.remote.RemoteWebDriver;

import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Parameters;
import org.testng.asserts.SoftAssert;
import org.openqa.selenium.UsernameAndPassword;

import utilities.ConfigReader;

public class BaseClass {

    // ThreadLocal for parallel execution
    public static ThreadLocal<WebDriver> tdriver =
            new ThreadLocal<>();

    public WebDriver driver;

    // Initialize logger immediately
    public Logger logger = LogManager.getLogger(getClass());

    public Properties properties;

    SoftAssert softAssert = new SoftAssert();

    // LambdaTest credentials from environment variables
    private final String LT_USERNAME =
            System.getenv("zubair_mirza_us");

    private final String LT_ACCESS_KEY =
            System.getenv("agVXGHeM5JfSz8KniX8BEtEoMBoVACar4lZrkbngJa9d6vcmAT");


    // ==========================================
    // Setup
    // ==========================================

    @BeforeClass(alwaysRun = true)
    @Parameters({"os", "browser"})
    public void setUp(String os, String br) throws IOException {

        logger.info("========== Starting Test Setup ==========");
        logger.info("Operating System: " + os);
        logger.info("Browser: " + br);

        // Load configuration properties
        ConfigReader configReader = new ConfigReader();
        properties = configReader.getProperties();

        String executionEnv = properties
                .getProperty("execution_env", "local")
                .trim()
                .toLowerCase(Locale.ROOT);

        logger.info("Execution Environment: " + executionEnv);

        try {

            switch (executionEnv) {

                case "lambdatest":

                    driver = initializeLambdaTestDriver(os, br);
                    break;

                case "remote":

                    MutableCapabilities capabilities =
                            configureBrowserCapabilities(br);

                    configureOSCapabilities(os, capabilities);

                    driver = new RemoteWebDriver(
                            URI.create(
                                "http://localhost:4444/wd/hub"
                            ).toURL(),
                            capabilities
                    );

                    break;

                case "local":

                    driver = initializeLocalDriver(br);
                    break;

                default:

                    throw new IllegalArgumentException(
                            "Invalid execution environment: "
                            + executionEnv);
            }

            // Validate driver initialization
            if (driver == null) {

                throw new IllegalStateException(
                        "WebDriver initialization failed for: " + br);
            }

            // Store driver in ThreadLocal
            setDriver(driver);

            driver = getDriver();

            // Configure browser
            driver.manage().deleteAllCookies();

            driver.manage().timeouts()
                    .implicitlyWait(Duration.ofSeconds(10));

            driver.manage().window().maximize();

            logger.info("WebDriver initialized successfully: " + br);

            logger.info("========== Setup Completed ==========");

        } catch (Exception e) {

            logger.error("WebDriver setup failed", e);

            // Clean up partially initialized driver
            try {

                if (driver != null) {
                    driver.quit();
                }

            } catch (Exception cleanupException) {

                logger.warn("Driver cleanup failed",
                        cleanupException);

            } finally {

                tdriver.remove();
                driver = null;
            }

            throw new IllegalStateException(
                    "Unable to initialize WebDriver for: " + br, e);
        }
    }


    // ==========================================
    // ThreadLocal WebDriver
    // ==========================================

    public static void setDriver(WebDriver driver) {

        tdriver.set(driver);
    }

    public static WebDriver getDriver() {

        return tdriver.get();
    }


    // ==========================================
    // Configure Operating System
    // ==========================================

    private void configureOSCapabilities(
            String os, MutableCapabilities capabilities) {

        switch (os.toLowerCase(Locale.ROOT)) {

            case "windows":

                capabilities.setCapability(
                        "platformName", "windows");
                break;

            case "linux":

                capabilities.setCapability(
                        "platformName", "linux");
                break;

            case "mac":

                capabilities.setCapability(
                        "platformName", "mac");
                break;

            default:

                throw new IllegalArgumentException(
                        "Invalid operating system: " + os);
        }
    }


    // ==========================================
    // Configure Browser Options
    // ==========================================

    private MutableCapabilities configureBrowserCapabilities(
            String browser) {

        switch (browser.toLowerCase(Locale.ROOT)) {

            case "chrome":

                return getChromeOptions();

            case "edge":

                return getEdgeOptions();

            case "firefox":

                return getFirefoxOptions();

            default:

                throw new IllegalArgumentException(
                        "Invalid browser: " + browser);
        }
    }


    // ==========================================
    // Chrome Options
    // ==========================================

    private ChromeOptions getChromeOptions() {

        ChromeOptions options = new ChromeOptions();

        options.addArguments(
                "--disable-notifications",
                "--disable-popup-blocking",
                "--disable-extensions",
                "--disable-infobars"
        );

        options.setAcceptInsecureCerts(true);

        return options;
    }


    // ==========================================
    // Edge Options
    // ==========================================

    private EdgeOptions getEdgeOptions() {

        EdgeOptions options = new EdgeOptions();

        options.addArguments(
                "--disable-notifications",
                "--disable-popup-blocking",
                "--disable-extensions",
                "--disable-infobars"
        );

        options.setAcceptInsecureCerts(true);

        return options;
    }


    // ==========================================
    // Firefox Options
    // ==========================================

    private FirefoxOptions getFirefoxOptions() {

        FirefoxOptions options = new FirefoxOptions();

        options.setAcceptInsecureCerts(true);

        options.addPreference(
                "dom.webnotifications.enabled", false);

        options.addPreference(
                "dom.disable_open_during_load", true);

        options.addPreference(
                "extensions.showRecommendedInstalled", false);

        return options;
    }


    // ==========================================
    // Local Browser Execution
    // ==========================================

    private WebDriver initializeLocalDriver(String browser) {

        switch (browser.toLowerCase(Locale.ROOT)) {

            case "chrome":

                logger.info("Launching Chrome browser");

                return new ChromeDriver(getChromeOptions());

            case "edge":

                logger.info("Launching Edge browser");

                return new EdgeDriver(getEdgeOptions());

            case "firefox":

                logger.info("Launching Firefox browser");

                return new FirefoxDriver(getFirefoxOptions());

            default:

                throw new IllegalArgumentException(
                        "Unsupported local browser: " + browser);
        }
    }



 // ==========================================
 // LambdaTest Execution
 // ==========================================

 private WebDriver initializeLambdaTestDriver(
         String os, String browser) throws IOException {

     if (LT_USERNAME == null || LT_USERNAME.isBlank()
             || LT_ACCESS_KEY == null || LT_ACCESS_KEY.isBlank()) {

         throw new IllegalStateException(
                 "LambdaTest credentials are missing.");
     }

     MutableCapabilities capabilities =
             configureBrowserCapabilities(browser);

     // Configure browser version
     capabilities.setCapability("browserVersion", "latest");

     HashMap<String, Object> ltOptions = new HashMap<>();

     // Configure operating system
     switch (os.toLowerCase(Locale.ROOT)) {

         case "windows":
             ltOptions.put("platformName", "Windows 11");
             break;

         default:
             throw new IllegalArgumentException(
                     "Unsupported LambdaTest OS: " + os);
     }

     // LambdaTest capabilities
     ltOptions.put("build", "OpencartLambdaTestBuild");
     ltOptions.put("project", "OpencartLambdaTestProject");
     ltOptions.put("name", getClass().getSimpleName() + " - " + browser);
     ltOptions.put("resolution", "1920x1080");
     ltOptions.put("visual", true);
     ltOptions.put("video", true);
     ltOptions.put("network", true);
     ltOptions.put("console", true);
     ltOptions.put("w3c", true);

     capabilities.setCapability("LT:Options", ltOptions);

     logger.info("Launching LambdaTest browser: " + browser);

     return RemoteWebDriver.builder()
             .address("https://hub.lambdatest.com/wd/hub")
             .authenticateAs(
                     new UsernameAndPassword(
                             LT_USERNAME, LT_ACCESS_KEY))
             .oneOf(capabilities)
             .build();
 }
    

    // ==========================================
    // Teardown
    // ==========================================

    @AfterClass(alwaysRun = true)
    public void tearDown() {

        logger.info("========== Starting Teardown ==========");

        WebDriver currentDriver = getDriver();

        try {

            if (currentDriver != null) {

                currentDriver.quit();

                logger.info("WebDriver closed successfully.");

            } else {

                logger.warn("No WebDriver instance to close.");
            }

        } catch (Exception e) {

            logger.error("Error while closing WebDriver", e);

        } finally {

            tdriver.remove();

            driver = null;

            logger.info("WebDriver removed from ThreadLocal.");
        }

        logger.info("========== Teardown Completed ==========");
    }


    // ==========================================
    // Random Alphabetic String
    // ==========================================

    public String generateString() {

        return RandomStringUtils.secure()
                .nextAlphabetic(10);
    }


    // ==========================================
    // Random Numeric String
    // ==========================================

    public String generateNumber() {

        return RandomStringUtils.secure()
                .nextNumeric(10);
    }


    // ==========================================
    // Random Alphanumeric String
    // ==========================================

    public String generateAlphaNumeric() {

        String generatedString =
                RandomStringUtils.secure().nextAlphabetic(3);

        String generatedNumber =
                RandomStringUtils.secure().nextNumeric(3);

        return generatedString + "@" + generatedNumber;
    }
}
//day 60 112
//https://platform.openai.com/settings/organization/billing/overview
// for my AI Training


