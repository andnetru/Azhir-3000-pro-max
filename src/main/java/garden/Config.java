package garden;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;

/**
 * Client side visual preferences. Stored in config/duskgarden-client.properties.
 * Purely cosmetic: nothing here changes combat results.
 */
final class Config {
    static boolean hitboxes = false;

    private static Path path() {
        return FabricLoader.getInstance().getConfigDir().resolve("duskgarden-client.properties");
    }

    static void load() {
        Path p = Config.path();
        if (!Files.exists(p)) {
            return;
        }
        Properties props = new Properties();
        try (InputStream in = Files.newInputStream(p)) {
            props.load(in);
            Config.hitboxes = Boolean.parseBoolean(props.getProperty("hitboxes", "false"));
        } catch (IOException ignored) {
        }
    }

    static void save() {
        Properties props = new Properties();
        props.setProperty("hitboxes", Boolean.toString(Config.hitboxes));
        try (OutputStream out = Files.newOutputStream(Config.path())) {
            props.store(out, "Dusk Garden client options");
        } catch (IOException ignored) {
        }
    }
}
