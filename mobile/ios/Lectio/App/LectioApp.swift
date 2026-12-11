import SwiftUI

/// How the app was started. Normal launches keep the library in
/// Application Support/Lectio, in the same layout as the desktop app.
///
/// Debug builds only (the App Store build is Release, so none of this can be
/// switched on there, ADR-037): UI tests pass `-LectioFreshStart YES` (an
/// empty library in a temporary folder), `-LectioTestAudio YES` (a test tone
/// instead of the microphone and a silent clock instead of the speaker,
/// because CI Simulators have no audio hardware) and, for the store
/// screenshots, `-LectioSampleLibrary YES` (the sample lecture). A fresh
/// start skips the welcome tour unless `-LectioShowWelcome YES` asks for it.
struct LaunchOptions {
    let dataDirectory: URL
    let usesTestAudio: Bool
    let addsSampleLibrary: Bool
    let showsWelcome: Bool

    static func current() -> LaunchOptions {
        #if DEBUG
        let defaults = UserDefaults.standard
        let fresh = defaults.bool(forKey: "LectioFreshStart")
        return LaunchOptions(
            dataDirectory: fresh ? testDirectory() : libraryDirectory(),
            usesTestAudio: defaults.bool(forKey: "LectioTestAudio"),
            addsSampleLibrary: fresh && defaults.bool(forKey: "LectioSampleLibrary"),
            showsWelcome: fresh ? defaults.bool(forKey: "LectioShowWelcome") : !WelcomeView.hasBeenSeen
        )
        #else
        return LaunchOptions(
            dataDirectory: libraryDirectory(),
            usesTestAudio: false,
            addsSampleLibrary: false,
            showsWelcome: !WelcomeView.hasBeenSeen
        )
        #endif
    }

    static func libraryDirectory() -> URL {
        let base = FileManager.default.urls(for: .applicationSupportDirectory, in: .userDomainMask)[0]
        return base.appendingPathComponent("Lectio", isDirectory: true)
    }

    #if DEBUG
    private static func testDirectory() -> URL {
        let directory = FileManager.default.temporaryDirectory.appendingPathComponent("LectioUITest", isDirectory: true)
        if FileManager.default.fileExists(atPath: directory.path) {
            do {
                try FileManager.default.removeItem(at: directory)
            } catch {
                NSLog("Lectio: could not clear the test library: %@", error.localizedDescription)
            }
        }
        return directory
    }
    #endif
}

/// The library and the audio, shared by every screen.
@MainActor
final class AppModel: ObservableObject {
    let library: LectioLibrary
    let recorder: RecorderModel
    let player: PlayerModel
    let models: ModelStore
    /// Bumped after every change, so screens that show library data reload.
    @Published private(set) var revision = 0
    /// The welcome tour is on screen (first launch, or Settings > Show the
    /// welcome tour).
    @Published var touring: Bool
    /// Notes typed but not added yet, by lecture. Kept here so leaving a
    /// lecture doesn't lose them (ADR-042); Home marks those lectures.
    @Published private(set) var drafts: [String: String] = [:]

    init(library: LectioLibrary, options: LaunchOptions) {
        self.library = library
        touring = options.showsWelcome
        let testAudio = options.usesTestAudio
        recorder = RecorderModel(
            library: library,
            makeSource: { testAudio ? ToneSource() as AudioSource : MicrophoneSource() },
            usesAudioSession: !testAudio
        )
        player = PlayerModel(output: testAudio ? ClockOutput() as AudioOutput : EngineOutput(), usesAudioSession: !testAudio)
        models = ModelStore(dataDirectory: options.dataDirectory)
        recorder.onFinished = { [weak self] _ in self?.changed() }
    }

    func changed() {
        revision &+= 1
    }

    func keepDraft(_ text: String, for sessionId: String) {
        let blank = text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty
        if blank {
            if drafts[sessionId] != nil { drafts[sessionId] = nil }
        } else if drafts[sessionId] != text {
            drafts[sessionId] = text
        }
    }

    func finishTour() {
        WelcomeView.hasBeenSeen = true
        touring = false
    }
}

/// Opens the library once at launch; if that fails the app says why
/// instead of crashing.
@MainActor
final class Startup: ObservableObject {
    let app: AppModel?
    let problem: String

    init(options: LaunchOptions = .current()) {
        do {
            try FileManager.default.createDirectory(at: options.dataDirectory, withIntermediateDirectories: true)
            let library = try LectioLibrary.open(dataDir: options.dataDirectory.path)
            if options.addsSampleLibrary {
                _ = try library.addSampleLibrary()
            }
            app = AppModel(library: library, options: options)
            problem = ""
        } catch {
            app = nil
            problem = errorText(error)
        }
    }
}

@main
struct LectioApp: App {
    @StateObject private var startup = Startup()
    @Environment(\.scenePhase) private var scenePhase

    var body: some Scene {
        WindowGroup {
            if let app = startup.app {
                RootView(app: app)
                    .environmentObject(app)
                    .environmentObject(app.recorder)
                    .environmentObject(app.player)
                    .environmentObject(app.models)
            } else {
                VStack(spacing: 12) {
                    Image(systemName: "exclamationmark.triangle")
                        .font(.largeTitle)
                        .accessibilityHidden(true)
                    Text("Lectio can't open your notes")
                        .font(.headline)
                    Text(startup.problem)
                        .font(.body)
                        .multilineTextAlignment(.center)
                }
                .padding()
            }
        }
        .onChange(of: scenePhase) { phase in
            // Background audio is for recording only (a lecture keeps
            // recording with the screen locked); playback stops when the app
            // leaves the screen (ADR-037).
            if phase == .background {
                startup.app?.player.pause()
            }
        }
    }
}
