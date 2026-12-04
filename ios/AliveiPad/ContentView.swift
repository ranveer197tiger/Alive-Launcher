import SwiftUI

private enum AlivePalette {
    static let background = Color(red: 0.035, green: 0.025, blue: 0.10)
    static let panel = Color(red: 0.095, green: 0.065, blue: 0.19)
    static let purple = Color(red: 0.62, green: 0.38, blue: 1.0)
    static let muted = Color(red: 0.68, green: 0.65, blue: 0.78)
}

struct ContentView: View {
    @State private var selectedTab = "Home"
    @State private var selectedVersion = "1.21.11"
    @State private var showingInfo = false

    private let versions = ["1.21.11", "1.21.10", "1.21.8", "1.20.4"]

    var body: some View {
        ZStack {
            AlivePalette.background.ignoresSafeArea()
            GeometryReader { proxy in
                HStack(spacing: 0) {
                    sidebar
                        .frame(width: min(220, proxy.size.width * 0.24))
                    ScrollView(showsIndicators: false) {
                        VStack(alignment: .leading, spacing: 22) {
                            header
                            hero
                            HStack(alignment: .top, spacing: 16) {
                                versionCard
                                quickInfoCard
                            }
                            librarySection
                        }
                        .padding(28)
                        .frame(maxWidth: 1100, alignment: .leading)
                    }
                }
            }
        }
        .preferredColorScheme(.dark)
        .alert("Minecraft runtime not included", isPresented: $showingInfo) {
            Button("Got it", role: .cancel) { }
        } message: {
            Text("This is the iPad launcher interface prototype. It can organize profiles and files, but it does not currently run Minecraft Java Edition.")
        }
    }

    private var sidebar: some View {
        VStack(alignment: .leading, spacing: 28) {
            HStack(spacing: 10) {
                Image(systemName: "sparkles")
                    .font(.title2.bold())
                    .foregroundStyle(AlivePalette.purple)
                Text("ALIVE")
                    .font(.system(size: 21, weight: .black, design: .rounded))
                    .tracking(2)
            }
            .padding(.top, 12)

            VStack(alignment: .leading, spacing: 9) {
                navItem("Home", icon: "square.grid.2x2.fill")
                navItem("Versions", icon: "cube.transparent")
                navItem("Mods", icon: "puzzlepiece.extension")
                navItem("Resource Packs", icon: "photo.stack")
                navItem("Profiles", icon: "person.crop.circle")
            }

            Spacer()

            VStack(alignment: .leading, spacing: 6) {
                Text("ALIVE FOR iPAD")
                    .font(.caption2.bold())
                    .tracking(1.4)
                    .foregroundStyle(AlivePalette.muted)
                Text("iPadOS 16+")
                    .font(.caption)
                    .foregroundStyle(.white.opacity(0.8))
            }
            .padding(.bottom, 18)
        }
        .padding(.horizontal, 18)
        .background(Color.white.opacity(0.035))
        .overlay(alignment: .trailing) {
            Rectangle().fill(Color.white.opacity(0.07)).frame(width: 1)
        }
    }

    private func navItem(_ title: String, icon: String) -> some View {
        Button {
            selectedTab = title
        } label: {
            HStack(spacing: 12) {
                Image(systemName: icon).frame(width: 20)
                Text(title).font(.system(size: 14, weight: .semibold))
                Spacer(minLength: 0)
            }
            .foregroundStyle(selectedTab == title ? .white : AlivePalette.muted)
            .padding(.horizontal, 13)
            .padding(.vertical, 12)
            .background {
                if selectedTab == title {
                    RoundedRectangle(cornerRadius: 12)
                        .fill(AlivePalette.purple.opacity(0.22))
                        .overlay(alignment: .leading) {
                            Capsule().fill(AlivePalette.purple).frame(width: 3).padding(.vertical, 7)
                        }
                }
            }
        }
        .buttonStyle(.plain)
    }

    private var header: some View {
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text("YOUR MINECRAFT SPACE")
                    .font(.caption.bold())
                    .tracking(2)
                    .foregroundStyle(AlivePalette.muted)
                Text(selectedTab)
                    .font(.system(size: 30, weight: .bold, design: .rounded))
            }
            Spacer()
            Button { showingInfo = true } label: {
                Image(systemName: "info.circle")
                    .font(.title3)
                    .foregroundStyle(AlivePalette.muted)
                    .padding(12)
                    .background(AlivePalette.panel, in: Circle())
            }
            .buttonStyle(.plain)
        }
    }

    private var hero: some View {
        ZStack(alignment: .leading) {
            RoundedRectangle(cornerRadius: 24)
                .fill(
                    LinearGradient(
                        colors: [Color(red: 0.25, green: 0.12, blue: 0.48), Color(red: 0.10, green: 0.08, blue: 0.28), Color(red: 0.06, green: 0.12, blue: 0.25)],
                        startPoint: .topLeading,
                        endPoint: .bottomTrailing
                    )
                )
            Circle()
                .fill(AlivePalette.purple.opacity(0.20))
                .frame(width: 220, height: 220)
                .blur(radius: 2)
                .offset(x: 480, y: -65)
            VStack(alignment: .leading, spacing: 12) {
                Text("WELCOME BACK")
                    .font(.caption.bold())
                    .tracking(2)
                    .foregroundStyle(.white.opacity(0.72))
                Text("Your world.\nYour way.")
                    .font(.system(size: 34, weight: .bold, design: .rounded))
                Text("A clean home for your Minecraft profiles and files.")
                    .font(.subheadline)
                    .foregroundStyle(.white.opacity(0.76))
                Button { showingInfo = true } label: {
                    Label("Launch", systemImage: "play.fill")
                        .font(.subheadline.bold())
                        .foregroundStyle(.white)
                        .padding(.horizontal, 20)
                        .padding(.vertical, 12)
                        .background(AlivePalette.purple, in: Capsule())
                }
                .buttonStyle(.plain)
                .padding(.top, 4)
            }
            .padding(28)
        }
        .frame(height: 230)
        .clipShape(RoundedRectangle(cornerRadius: 24))
    }

    private var versionCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            cardHeading("GAME VERSION", icon: "cube")
            Text("Select a profile version")
                .font(.caption)
                .foregroundStyle(AlivePalette.muted)
            Picker("Version", selection: $selectedVersion) {
                ForEach(versions, id: \.self) { version in
                    Text(version).tag(version)
                }
            }
            .pickerStyle(.menu)
            .tint(.white)
            .padding(12)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(Color.white.opacity(0.06), in: RoundedRectangle(cornerRadius: 12))
            Text("Selected: Java Edition")
                .font(.caption2)
                .foregroundStyle(AlivePalette.muted)
        }
        .cardStyle()
    }

    private var quickInfoCard: some View {
        VStack(alignment: .leading, spacing: 14) {
            cardHeading("DEVICE STATUS", icon: "ipad")
            statusLine("Platform", value: "iPadOS")
            statusLine("Launcher", value: "Preview")
            statusLine("Runtime", value: "Not installed")
            Text("This build is a UI prototype.")
                .font(.caption2)
                .foregroundStyle(AlivePalette.muted)
        }
        .cardStyle()
    }

    private var librarySection: some View {
        VStack(alignment: .leading, spacing: 14) {
            HStack {
                Text("YOUR LIBRARY").font(.headline.bold())
                Spacer()
                Text("COMING NEXT").font(.caption2.bold()).tracking(1).foregroundStyle(AlivePalette.muted)
            }
            HStack(spacing: 14) {
                libraryTile("Mods", detail: "Manage .jar files", icon: "puzzlepiece.extension")
                libraryTile("Resource Packs", detail: "Organize packs", icon: "square.3.layers.3d")
                libraryTile("Profiles", detail: "Keep setups separate", icon: "person.crop.square")
            }
        }
    }

    private func cardHeading(_ title: String, icon: String) -> some View {
        HStack(spacing: 8) {
            Image(systemName: icon).foregroundStyle(AlivePalette.purple)
            Text(title).font(.caption.bold()).tracking(1.1)
        }
    }

    private func statusLine(_ title: String, value: String) -> some View {
        HStack {
            Text(title).foregroundStyle(AlivePalette.muted)
            Spacer()
            Text(value).fontWeight(.semibold)
        }
        .font(.caption)
    }

    private func libraryTile(_ title: String, detail: String, icon: String) -> some View {
        VStack(alignment: .leading, spacing: 12) {
            Image(systemName: icon)
                .font(.title2)
                .foregroundStyle(AlivePalette.purple)
            Text(title).font(.subheadline.bold())
            Text(detail).font(.caption2).foregroundStyle(AlivePalette.muted)
        }
        .frame(maxWidth: .infinity, minHeight: 105, alignment: .leading)
        .padding(16)
        .background(AlivePalette.panel, in: RoundedRectangle(cornerRadius: 16))
    }
}

private extension View {
    func cardStyle() -> some View {
        self
            .frame(maxWidth: .infinity, minHeight: 150, alignment: .topLeading)
            .padding(18)
            .background(AlivePalette.panel, in: RoundedRectangle(cornerRadius: 18))
    }
}
