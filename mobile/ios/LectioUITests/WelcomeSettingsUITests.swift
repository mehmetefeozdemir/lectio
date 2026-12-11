import XCTest

/// The changes from the testers' report (ADR-042): the welcome tour, Settings
/// with Help, and a typed note that survives leaving the lecture. Screenshots
/// are kept as test attachments; CI exports them as artifacts.
final class WelcomeSettingsUITests: XCTestCase {
    private static let wait: TimeInterval = 10

    override func setUp() {
        continueAfterFailure = false
    }

    func testWelcomeSettingsAndKeptNote() throws {
        let app = XCUIApplication()
        app.launchArguments += ["-LectioFreshStart", "YES", "-LectioTestAudio", "YES", "-LectioShowWelcome", "YES"]
        app.launch()

        // The tour, page by page.
        let next = app.buttons["welcome.next"]
        XCTAssertTrue(next.waitForExistence(timeout: Self.wait))
        for page in 1...4 {
            screenshot(app, "update-01-welcome-\(page)")
            next.tap()
        }
        XCTAssertTrue(app.buttons["home.newCourse"].waitForExistence(timeout: Self.wait))

        // Settings and Help.
        app.buttons["home.settings"].tap()
        XCTAssertTrue(app.buttons["settings.done"].waitForExistence(timeout: Self.wait))
        screenshot(app, "update-02-settings")
        app.buttons["settings.help"].tap()
        XCTAssertTrue(app.staticTexts["How do I start?"].waitForExistence(timeout: Self.wait))
        screenshot(app, "update-03-help")
        app.navigationBars.buttons.element(boundBy: 0).tap()
        app.buttons["settings.done"].tap()

        // A course and a lecture.
        app.buttons["home.newCourse"].tap()
        let courseAlert = app.alerts["New course"]
        XCTAssertTrue(courseAlert.waitForExistence(timeout: Self.wait))
        courseAlert.textFields.firstMatch.tap()
        courseAlert.textFields.firstMatch.typeText("Biology")
        courseAlert.buttons["Create"].tap()
        let newLecture = app.buttons["home.newLecture"]
        XCTAssertTrue(newLecture.waitForExistence(timeout: Self.wait))
        newLecture.tap()
        let title = app.textFields["newLecture.title"]
        XCTAssertTrue(title.waitForExistence(timeout: Self.wait))
        title.coordinate(withNormalizedOffset: CGVector(dx: 0.97, dy: 0.5)).tap()
        let suggested = (title.value as? String) ?? ""
        title.typeText(String(repeating: XCUIKeyboardKey.delete.rawValue, count: suggested.count) + "Cells")
        app.buttons["newLecture.create"].tap()

        // A note typed but not added, then back to Home (iPhone).
        let composer = app.descendants(matching: .any)["composer.text"]
        XCTAssertTrue(composer.waitForExistence(timeout: Self.wait))
        composer.tap()
        composer.typeText("Mitochondria")
        if UIDevice.current.userInterfaceIdiom == .phone {
            app.navigationBars.buttons.element(boundBy: 0).tap()
        }
        XCTAssertTrue(app.descendants(matching: .any)["row.draft"].waitForExistence(timeout: Self.wait))
        screenshot(app, "update-04-note-kept")

        // Back in the lecture, the note is still there.
        app.staticTexts["Cells"].firstMatch.tap()
        let kept = expectation(for: NSPredicate(format: "value == 'Mitochondria'"), evaluatedWith: composer)
        wait(for: [kept], timeout: Self.wait)
        screenshot(app, "update-05-note-back")
    }

    private func screenshot(_ app: XCUIApplication, _ name: String) {
        let attachment = XCTAttachment(screenshot: app.screenshot())
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}
