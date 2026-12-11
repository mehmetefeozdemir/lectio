import StoreKit
import SwiftUI

/// Settings, opened from the gear on Home (ADR-042): share and rate the app,
/// help, feedback by email and the welcome tour again.
struct SettingsView: View {
    /// The app's public page (the App Store link once the app has one).
    static let appPage = URL(string: "https://mehmetefeozdemir.github.io/lectio/")!
    /// Also on the public support page.
    static let feedbackAddress = "mehmetefecan@gmail.com"

    @EnvironmentObject private var app: AppModel
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @Environment(\.requestReview) private var requestReview

    var body: some View {
        NavigationStack {
            List {
                Section("Spread the word") {
                    ShareLink(
                        item: Self.appPage,
                        subject: Text("Lectio"),
                        message: Text("I take my lecture notes with Lectio: tap any note to hear that moment again.")
                    ) {
                        Label("Share Lectio", systemImage: "square.and.arrow.up")
                    }
                    .accessibilityIdentifier("settings.share")
                    Button {
                        requestReview()
                    } label: {
                        Label("Rate Lectio", systemImage: "star")
                    }
                    .accessibilityIdentifier("settings.rate")
                }
                Section("Help") {
                    NavigationLink {
                        HelpView()
                    } label: {
                        Label("Help and questions", systemImage: "questionmark.circle")
                    }
                    .accessibilityIdentifier("settings.help")
                    Button {
                        if let url = Self.feedbackURL() { openURL(url) }
                    } label: {
                        Label("Send feedback", systemImage: "envelope")
                    }
                    .accessibilityIdentifier("settings.feedback")
                    Button {
                        dismiss()
                        app.touring = true
                    } label: {
                        Label("Show the welcome tour", systemImage: "sparkles")
                    }
                    .accessibilityIdentifier("settings.tour")
                }
                Section {
                    Text("Lectio \(Self.version)")
                        .foregroundStyle(.secondary)
                }
            }
            .navigationTitle("Settings")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .confirmationAction) {
                    Button("Done") { dismiss() }
                        .accessibilityIdentifier("settings.done")
                }
            }
        }
    }

    static var version: String {
        let info = Bundle.main.infoDictionary
        let version = info?["CFBundleShortVersionString"] as? String ?? "?"
        let build = info?["CFBundleVersion"] as? String ?? "?"
        return "\(version) (\(build))"
    }

    static func feedbackURL() -> URL? {
        var parts = URLComponents()
        parts.scheme = "mailto"
        parts.path = feedbackAddress
        let device = UIDevice.current
        parts.queryItems = [
            URLQueryItem(name: "subject", value: "Lectio feedback (iOS \(version))"),
            URLQueryItem(name: "body", value: "\n\n---\nLectio \(version), \(device.model), iOS \(device.systemVersion)"),
        ]
        return parts.url
    }
}

/// Short answers to the questions testers and students ask most.
struct HelpView: View {
    static let questions: [(String, String)] = [
        ("How do I start?",
         "Make a course on Home, tap + for a new lecture, then tap Record. Write notes while you listen."),
        ("How do I hear a moment again?",
         "Tap the play button on a note. Playback starts from the moment you began writing it."),
        ("Does it keep recording with the screen off?",
         "Yes. Lectio keeps recording when the screen locks or you switch apps, until you tap Stop."),
        ("What if I leave a lecture with a note I haven't added?",
         "Lectio keeps it. Home marks that lecture, and the note is still there when you open it again."),
        ("How do I add slides?",
         "Open the Slides tab and add a PDF. You can write and highlight on each page."),
        ("How does transcription work?",
         "In the Transcript tab, download a speech model once. After that it runs on your device, without the internet."),
        ("How do I share my notes?",
         "Tap the share button in a lecture and pick PDF, Word or Markdown."),
        ("Where are my notes kept?",
         "On your device only. Lectio has no account and sends nothing to a server."),
    ]

    var body: some View {
        List(Self.questions, id: \.0) { item in
            VStack(alignment: .leading, spacing: 6) {
                Text(item.0)
                    .font(.headline)
                Text(item.1)
                    .foregroundStyle(.secondary)
            }
            .padding(.vertical, 4)
            .accessibilityElement(children: .combine)
        }
        .navigationTitle("Help")
        .accessibilityIdentifier("help.list")
    }
}
