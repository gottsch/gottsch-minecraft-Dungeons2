package mod.gottsch.neo.dungeons2.testutil;

import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

/**
 * {@code Class.getResource} for the unit tests, folders included.
 *
 * <p>On 26.1 the unit tests run under FML's {@code TransformingClassLoader}, which finds a
 * resource file but answers {@code null} for a resource folder. The tests walk folders of
 * shipped data, so a folder is looked up under the resource roots instead: the folders that
 * hold {@code pack.mcmeta} (the mod's resources) and this class's own test resources.</p>
 *
 * @author Mark Gottschling on 12/18/2026
 */
public final class TestResources {

    private static final List<Path> ROOTS = roots();

    private TestResources() {}

    /** The resource at the absolute path {@code path}, file or folder, or null. */
    public static URL get(String path) {
        URL url = TestResources.class.getResource(path);
        if (url != null) {
            return url;
        }
        String relative = path.startsWith("/") ? path.substring(1) : path;
        for (Path root : ROOTS) {
            Path candidate = root.resolve(relative);
            if (Files.exists(candidate)) {
                try {
                    return candidate.toUri().toURL();
                } catch (Exception e) {
                    throw new IllegalStateException("could not resolve " + candidate, e);
                }
            }
        }
        return null;
    }

    private static List<Path> roots() {
        List<Path> roots = new ArrayList<>();
        for (String anchor : new String[] {"/pack.mcmeta", "/META-INF/neoforge.mods.toml"}) {
            URL url = TestResources.class.getResource(anchor);
            if (url == null || !"file".equals(url.getProtocol())) {
                continue;
            }
            try {
                Path file = Paths.get(url.toURI());
                Path root = anchor.startsWith("/META-INF") ? file.getParent().getParent() : file.getParent();
                if (!roots.contains(root)) {
                    roots.add(root);
                }
            } catch (Exception e) {
                throw new IllegalStateException("could not resolve " + url, e);
            }
        }
        return roots;
    }
}
