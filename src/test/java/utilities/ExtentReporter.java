
package utilities;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.aventstack.extentreports.reporter.configuration.Theme;

import testcases.BaseClass;

public class ExtentReporter implements ITestListener {

    private static ExtentReports extent;
    private static ExtentSparkReporter sparkReporter;

    private static ThreadLocal<ExtentTest> testNode =
            new ThreadLocal<>();

    private static Map<ITestContext, ExtentTest> testSuiteMap =
            new ConcurrentHashMap<>();

    private static String reportName;

    // Initialize ExtentReports
    public static synchronized ExtentReports getExtentInstance() {

        if (extent == null) {

            String timeStamp = new SimpleDateFormat(
                    "yyyy.MM.dd.HH.mm.ss.SSS").format(new Date());

            reportName = "Extent-Report-" + timeStamp + ".html";

            File reportDir = new File(
                    System.getProperty("user.dir") + "/reports");

            reportDir.mkdirs();

            String reportPath = reportDir.getAbsolutePath()
                    + "/" + reportName;

            sparkReporter = new ExtentSparkReporter(reportPath);

            sparkReporter.config()
                    .setDocumentTitle("Automated Test Report");

            sparkReporter.config()
                    .setReportName("Test Execution Summary");

            sparkReporter.config().setTheme(Theme.STANDARD);

            extent = new ExtentReports();
            extent.attachReporter(sparkReporter);

            extent.setSystemInfo("Host Name", "Localhost");
            extent.setSystemInfo("Environment", "QA");
            extent.setSystemInfo("User",
                    System.getProperty("user.name"));
        }

        return extent;
    }

    // Before starting each XML test
    @Override
    public void onStart(ITestContext context) {

        String suiteName = context.getSuite().getName();
        String testName = context.getName();

        String os = context.getCurrentXmlTest()
                .getParameter("os");

        String browser = context.getCurrentXmlTest()
                .getParameter("browser");

        ExtentTest suiteNode = getExtentInstance()
                .createTest(suiteName + " - " + testName);

        testSuiteMap.put(context, suiteNode);

        suiteNode.info("Suite started: " + suiteName);
        suiteNode.info("Test Name: " + testName);
        suiteNode.info("OS: " + os);
        suiteNode.info("Browser: " + browser);

        suiteNode.assignCategory("Suite: " + suiteName);

        if (browser != null) {
            suiteNode.assignDevice(browser);
        }
    }

    // Before starting each test method
    @Override
    public void onTestStart(ITestResult result) {

        ExtentTest methodNode = getOrCreateTestNode(result);

        testNode.set(methodNode);
    }

    // When test passes
    @Override
    public void onTestSuccess(ITestResult result) {

        ExtentTest test = getOrCreateTestNode(result);

        test.log(Status.PASS,
                result.getMethod().getMethodName() + " passed.");

        test.info("Execution Time: "
                + getExecutionTime(result) + " ms");

        testNode.remove();
    }

    // When test fails
    @Override
    public void onTestFailure(ITestResult result) {

        ExtentTest test = getOrCreateTestNode(result);

        test.log(Status.FAIL,
                result.getMethod().getMethodName() + " failed.");

        // Record original test failure
        if (result.getThrowable() != null) {
            test.fail(result.getThrowable());
        }

        // Capture failure screenshot
        try {

            String screenshotPath =
                    captureScreenshot(result.getName());

            if (screenshotPath != null) {

                test.addScreenCaptureFromPath(
                        screenshotPath, "Failure Screenshot");

            } else {

                test.warning(
                        "Screenshot skipped: WebDriver is unavailable.");
            }

        } catch (IOException | RuntimeException e) {

            test.warning("Unable to capture screenshot: "
                    + e.getMessage());
        }

        test.info("Execution Time: "
                + getExecutionTime(result) + " ms");

        testNode.remove();
    }

    // When test is skipped
    @Override
    public void onTestSkipped(ITestResult result) {

        ExtentTest test = getOrCreateTestNode(result);

        test.log(Status.SKIP,
                result.getMethod().getMethodName() + " skipped.");

        if (result.getThrowable() != null) {
            test.skip(result.getThrowable());
        }

        test.info("Execution Time: "
                + getExecutionTime(result) + " ms");

        testNode.remove();
    }

    // After finishing each XML test
    @Override
    public void onFinish(ITestContext context) {

        ExtentTest suiteNode = testSuiteMap.get(context);

        if (suiteNode != null) {

            suiteNode.info("Test finished: " + context.getName());

            suiteNode.info("Passed: "
                    + context.getPassedTests().size());

            suiteNode.info("Failed: "
                    + context.getFailedTests().size());

            suiteNode.info("Skipped: "
                    + context.getSkippedTests().size());
        }

        synchronized (ExtentReporter.class) {
            getExtentInstance().flush();
        }

        testSuiteMap.remove(context);
        testNode.remove();
    }

    // Get or create report node
    private ExtentTest getOrCreateTestNode(ITestResult result) {

        ExtentTest test = testNode.get();

        if (test == null) {

            ITestContext context = result.getTestContext();

            ExtentTest suiteNode = testSuiteMap.computeIfAbsent(
                    context,
                    key -> getExtentInstance()
                            .createTest(key.getName()));

            test = suiteNode.createNode(
                    result.getMethod().getMethodName());

            test.assignCategory(context.getName());

            testNode.set(test);
        }

        return test;
    }

    // Capture screenshot
    private String captureScreenshot(String testName)
            throws IOException {

        WebDriver driver = BaseClass.getDriver();

        // Prevent NullPointerException
        if (driver == null) {
            return null;
        }

        // Check screenshot support
        if (!(driver instanceof TakesScreenshot)) {
            return null;
        }

        String timestamp = new SimpleDateFormat(
                "yyyyMMddHHmmssSSS").format(new Date());

        File screenshotDir = new File(
                System.getProperty("user.dir") + "/screenshots");

        screenshotDir.mkdirs();

        String screenshotPath =
                screenshotDir.getAbsolutePath()
                + "/" + testName
                + "_" + timestamp
                + "_" + Thread.currentThread().threadId()
                + ".png";

        File sourceFile = ((TakesScreenshot) driver)
                .getScreenshotAs(OutputType.FILE);

        File targetFile = new File(screenshotPath);

        Files.copy(
                sourceFile.toPath(),
                targetFile.toPath(),
                StandardCopyOption.REPLACE_EXISTING);

        return targetFile.getAbsolutePath();
    }

    // Calculate execution time
    private long getExecutionTime(ITestResult result) {

        return result.getEndMillis() - result.getStartMillis();
    }
}

