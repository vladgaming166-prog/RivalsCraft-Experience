package com.rivalscraft.experience.integration;

import com.rivalscraft.experience.RivalsCraft;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collections;
import java.util.stream.Stream;

/**
 * Copies the bundled TaCZ gun pack into {@code .minecraft/tacz/} on first launch
 * so players do not have to install the zip by hand. Existing packs are left untouched.
 */
public final class GunPackInstaller {
    private static final Logger LOGGER = LoggerFactory.getLogger("RivalsCraft");
    private static final String BUNDLE = "/data/rivalscraft/bundled_gunpack/";
    private static final String MARKER = "gunpack.meta.json";

    private GunPackInstaller() {
    }

    public static void install() {
        Path dest = FMLPaths.GAMEDIR.get().resolve("tacz").resolve("RivalsCraft-Experience-GunPack");
        try {
            Files.createDirectories(dest);
            Path marker = dest.resolve(MARKER);
            if (Files.exists(marker)) {
                LOGGER.info("TaCZ gun pack already present at {}", dest);
                return;
            }
            var url = GunPackInstaller.class.getResource(BUNDLE + MARKER);
            if (url == null) {
                LOGGER.warn("Bundled gun pack is missing from the mod jar. Install RivalsCraft-Experience-GunPack.zip into tacz/ manually.");
                return;
            }
            URI uri = url.toURI();
            if ("jar".equals(uri.getScheme())) {
                try (FileSystem fs = FileSystems.newFileSystem(uri, Collections.emptyMap())) {
                    Path root = fs.getPath(BUNDLE);
                    copyTree(root, dest);
                }
            } else {
                copyTree(Path.of(uri), dest);
            }
            LOGGER.info("Installed RivalsCraft TaCZ gun pack into {}", dest);
        } catch (Exception e) {
            LOGGER.warn("Could not auto-install the TaCZ gun pack. Place the zip in the tacz folder. {}", e.toString());
        }
    }

    private static void copyTree(Path from, Path to) throws IOException {
        try (Stream<Path> walk = Files.walk(from)) {
            walk.forEach(source -> {
                try {
                    Path rel = from.relativize(source);
                    Path target = to.resolve(rel.toString());
                    if (Files.isDirectory(source)) {
                        Files.createDirectories(target);
                    } else {
                        Files.createDirectories(target.getParent());
                        try (InputStream in = Files.newInputStream(source)) {
                            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
                        }
                    }
                } catch (IOException ex) {
                    throw new RuntimeException(ex);
                }
            });
        }
    }

    public static void logTacz() {
        if (ModList.get().isLoaded(RivalsCraft.TACZ_MOD_ID)) {
            LOGGER.info("TaCZ detected. RivalsCraft firearms will use the custom gun pack ({}:assault_rifle / sniper_rifle / handgun).", RivalsCraft.MOD_ID);
        } else {
            LOGGER.info("TaCZ is not installed. RivalsCraft will use built-in fallback firearms. Fists and grenades still work.");
        }
    }
}
