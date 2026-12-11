import SwiftUI

/// A short tour on first launch, suggested by testers (ADR-042): what Lectio
/// does in four pages. Skip ends it at once; Settings can show it again.
struct WelcomeView: View {
    static let seenKey = "seenWelcome"

    static var hasBeenSeen: Bool {
        get { UserDefaults.standard.bool(forKey: seenKey) }
        set { UserDefaults.standard.set(newValue, forKey: seenKey) }
    }

    struct Page: Identifiable {
        let id: Int
        let symbol: String
        let title: String
        let text: String
    }

    static let pages = [
        Page(id: 0, symbol: "mic.fill", title: "Record the lecture",
             text: "Start recording and write notes as you listen. Each note remembers the moment you wrote it."),
        Page(id: 1, symbol: "rectangle.on.rectangle", title: "Bring the slides and the board",
             text: "Add the PDF slides and write on them, or take a photo of the board or a handout."),
        Page(id: 2, symbol: "magnifyingglass", title: "Transcribe and search",
             text: "Turn the recording into text on your phone, then search every lecture at once."),
        Page(id: 3, symbol: "graduationcap.fill", title: "Study and share",
             text: "Tap any note to hear that moment again, quiz yourself, and share your notes as PDF, Word or Markdown."),
    ]

    let onDone: () -> Void
    @State private var page = 0

    private var isLast: Bool { page == Self.pages.count - 1 }

    var body: some View {
        VStack(spacing: 0) {
            HStack {
                Spacer()
                if !isLast {
                    Button("Skip", action: onDone)
                        .accessibilityIdentifier("welcome.skip")
                }
            }
            .frame(height: 44)
            .padding(.horizontal)

            TabView(selection: $page) {
                ForEach(Self.pages) { item in
                    VStack(spacing: 20) {
                        Image(systemName: item.symbol)
                            .font(.system(size: 64))
                            .foregroundStyle(.tint)
                            .accessibilityHidden(true)
                        Text(item.title)
                            .font(.title2.weight(.semibold))
                            .multilineTextAlignment(.center)
                            .accessibilityAddTraits(.isHeader)
                        Text(item.text)
                            .font(.body)
                            .foregroundStyle(.secondary)
                            .multilineTextAlignment(.center)
                    }
                    .padding(32)
                    .frame(maxWidth: 520)
                    .tag(item.id)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .always))
            .indexViewStyle(.page(backgroundDisplayMode: .always))

            Button {
                if isLast {
                    onDone()
                } else {
                    withAnimation { page += 1 }
                }
            } label: {
                Text(isLast ? "Get started" : "Next")
                    .frame(maxWidth: 360)
            }
            .buttonStyle(.borderedProminent)
            .controlSize(.large)
            .padding()
            .accessibilityIdentifier("welcome.next")
        }
    }
}
