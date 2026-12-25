package tarottwin.shell

import java.nio.file.Path
import kotlin.io.path.Path

/** Where everything the person makes is kept. Once people have the app, a change here would lose their data. */
fun dataFolder(
    system: String = System.getProperty("os.name"),
    home: Path = Path(System.getProperty("user.home")),
    environment: Map<String, String> = System.getenv(),
): Path {
    if (system.startsWith("Windows")) return Path(environment.getValue("APPDATA"), "Tarot Twin")
    val shared = environment["XDG_DATA_HOME"]?.takeIf { it.startsWith("/") }?.let(::Path) ?: home.resolve(".local/share")
    return shared.resolve("tarot-twin")
}
