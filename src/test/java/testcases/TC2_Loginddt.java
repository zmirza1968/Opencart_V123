package testcases;

import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;

import pageobjects.HomePage;
import pageobjects.LoginPage;
import pageobjects.MyAccountPage;
import utilities.DataProviders;

public class TC2_Loginddt extends BaseClass {

	@Test(dataProvider = "loginData", dataProviderClass = DataProviders.class, groups = { "DataDriven" })

	public void testLogin(String email, String password, String expectedResult) {

		SoftAssert softAssert = new SoftAssert();

		logger.info("***** Starting TC2_Loginddt *****");

		// 1) Navigate to application URL
		String applicationUrl = properties.getProperty("appURL");
		driver.get(applicationUrl);

		// 2) Navigate to My Account and click Login
		HomePage homePage = new HomePage(driver);

		homePage.clickMyAccount();
		logger.info("Clicked on My Account link");

		LoginPage loginPage = homePage.clickLogin();
		logger.info("Clicked on Login link");

		// 3) Perform login with provided credentials
		loginPage.setEmail(email);
		loginPage.setPassword(password);
		loginPage.clickLogin();

		logger.info("Login credentials submitted");

		// 4) Check whether My Account page exists
		MyAccountPage myAccountPage = new MyAccountPage(driver);

		boolean isOnMyAccountPage = myAccountPage.isMyAccountPageExists();

		// 5) Validate login result
		if ("Valid".equalsIgnoreCase(expectedResult)) {

			if (isOnMyAccountPage) {

				myAccountPage.clickLogout();

				logger.info("Login successful as expected");
				softAssert.assertTrue(isOnMyAccountPage);

			} else {

				logger.error("Login failed with valid credentials");
				softAssert.fail("Login failed with valid credentials");
			}

		} else if ("Invalid".equalsIgnoreCase(expectedResult)) {

			if (isOnMyAccountPage) {

				myAccountPage.clickLogout();

				logger.error("Login successful with invalid credentials");
				softAssert.fail("Login successful with invalid credentials");

			} else {

				logger.info("Login failed as expected");
				softAssert.assertFalse(isOnMyAccountPage);
			}

		} else {

			logger.error("Invalid expected result in Excel");
			softAssert.fail("Expected result must be Valid or Invalid");
		}

		logger.info("***** Finished TC2_Loginddt *****");

		// 6) Validate assertions for each data combination
		softAssert.assertAll();
	}
}