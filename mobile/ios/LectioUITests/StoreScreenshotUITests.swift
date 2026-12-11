import XCTest

/// The App Store screenshots (ADR-039): the sample lecture on Home, its notes
/// while playing from a note, the slides with ink, the transcript and a quiz.
/// Run by tools/store/screenshots.sh on the 6.9" iPhone and 13" iPad
/// Simulators (light mode, a clean status bar), which exports the attachments
/// by name. Each one has a caption above it (ADR-042). Skipped in ordinary
/// test runs.
final class StoreScreenshotUITests: XCTestCase {
    private static let wait: TimeInterval = 15

    override func setUp() {
        continueAfterFailure = false
    }

    func testStoreScreenshots() throws {
        guard ProcessInfo.processInfo.environment["LECTIO_STORE_SCREENSHOTS"] == "1" else {
            throw XCTSkip("Run by tools/store/screenshots.sh")
        }
        let app = XCUIApplication()
        app.launchArguments += ["-LectioFreshStart", "YES", "-LectioTestAudio", "YES", "-LectioSampleLibrary", "YES"]
        app.launch()
        let isPad = UIDevice.current.userInterfaceIdiom == .pad

        let lecture = app.descendants(matching: .any).matching(NSPredicate(format: "label BEGINSWITH 'Graph traversal'")).firstMatch
        XCTAssertTrue(lecture.waitForExistence(timeout: Self.wait))
        if !isPad { shot("01-home") }

        // The lecture, playing from the note at 17:05, then paused there.
        lecture.tap()
        let play = app.buttons["audio.play"]
        XCTAssertTrue(play.waitForExistence(timeout: Self.wait))
        app.buttons["Play from 17 minutes, 5 seconds"].firstMatch.tap()
        wait(for: [expectation(for: NSPredicate(format: "label == 'Pause'"), evaluatedWith: play)], timeout: Self.wait)
        play.tap()
        shot(isPad ? "01-lecture" : "02-notes")

        app.buttons["Slides"].tap()
        let next = app.buttons["Next page"]
        XCTAssertTrue(next.waitForExistence(timeout: Self.wait))
        next.tap()
        shot("03-slides")

        app.buttons["Transcript"].tap()
        XCTAssertTrue(app.staticTexts["So let's look at breadth-first search."].waitForExistence(timeout: Self.wait))
        shot("04-transcript")

        app.buttons["Study"].tap()
        app.buttons["Quiz from my Definition notes"].tap()
        XCTAssertTrue(app.staticTexts["Question 1 of 3"].waitForExistence(timeout: Self.wait))
        shot("05-quiz")
    }

    /// The whole screen, status bar included (the script overrides it), with
    /// a caption above it on the app's colour (ADR-042). Same pixel size as
    /// the screen, so the store still accepts it.
    private func shot(_ name: String) {
        Thread.sleep(forTimeInterval: 1)
        let screen = XCUIScreen.main.screenshot().image
        let attachment = XCTAttachment(image: StoreFrame.withCaption(screen, StoreFrame.caption(for: name)))
        attachment.name = name
        attachment.lifetime = .keepAlways
        add(attachment)
    }
}

/// Puts a short caption above a store screenshot (ADR-042).
enum StoreFrame {
    static let background = UIColor(red: 0x4F / 255, green: 0x46 / 255, blue: 0xE5 / 255, alpha: 1)

    static func caption(for name: String) -> String {
        switch name {
        case let n where n.contains("home"): return "Every lecture, sorted by course"
        case let n where n.contains("notes") || n.contains("lecture"): return "Tap a note to hear that moment again"
        case let n where n.contains("slides"): return "Write and highlight on your PDF slides"
        case let n where n.contains("transcript"): return "Transcripts made on your phone"
        case let n where n.contains("quiz"): return "Quiz yourself from your own notes"
        default: return "Lectio"
        }
    }

    static func withCaption(_ screen: UIImage, _ caption: String) -> UIImage {
        let size = screen.size
        let format = UIGraphicsImageRendererFormat()
        format.scale = screen.scale
        format.opaque = true
        return UIGraphicsImageRenderer(size: size, format: format).image { _ in
            background.setFill()
            UIRectFill(CGRect(origin: .zero, size: size))

            let band = size.height * 0.17
            let paragraph = NSMutableParagraphStyle()
            paragraph.alignment = .center
            let attributes: [NSAttributedString.Key: Any] = [
                .font: UIFont.systemFont(ofSize: size.width * 0.062, weight: .bold),
                .foregroundColor: UIColor.white,
                .paragraphStyle: paragraph,
            ]
            let text = NSAttributedString(string: caption, attributes: attributes)
            let width = size.width * 0.86
            let bounds = text.boundingRect(with: CGSize(width: width, height: band), options: [.usesLineFragmentOrigin], context: nil)
            text.draw(in: CGRect(x: (size.width - width) / 2, y: (band - bounds.height) / 2 + size.height * 0.01, width: width, height: bounds.height))

            let margin = size.width * 0.04
            let room = CGSize(width: size.width - 2 * margin, height: size.height - band - margin)
            let scale = min(room.width / size.width, room.height / size.height)
            let shown = CGSize(width: size.width * scale, height: size.height * scale)
            let frame = CGRect(x: (size.width - shown.width) / 2, y: band, width: shown.width, height: shown.height)
            UIBezierPath(roundedRect: frame, cornerRadius: size.width * 0.04).addClip()
            screen.draw(in: frame)
        }
    }
}
