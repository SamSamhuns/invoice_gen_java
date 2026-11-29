package com.ssdgen.generator.documents.data.helper;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

/**
 * Tests the index of the files in common/ (STAB-4) and the reads from a packaged jar (PKG-1). Each test makes a small
 * classpath of its own, thus the tests do not need the resource bundle.
 */
public class HelperCommonResourcesTest {

    // The bundle stores "ö" as "o" followed by a combining diaeresis (Unicode form NFD). The metadata uses form NFC.
    private static final String NFD_LOGO = "common/logo/ae_en/Engel & Völkers Dubai.png";
    private static final String NFC_LOGO = "common/logo/ae_en/Engel & Völkers Dubai.png";
    private static final byte[] LOGO_BYTES = {1, 2, 3};

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void fileWithNfdNameInDirectoryOpensWithNfcName() throws IOException {
        Path root = tmp.newFolder("classes").toPath();
        Path logo = root.resolve(NFD_LOGO);
        Files.createDirectories(logo.getParent());
        Files.write(logo, LOGO_BYTES);

        try (URLClassLoader loader = new URLClassLoader(new URL[] {root.toUri().toURL()}, null)) {
            HelperCommon.CommonFiles files = new HelperCommon.CommonFiles(loader);
            assertTrue(files.has(NFC_LOGO));
            assertTrue(files.has(NFD_LOGO));
            assertArrayEquals(LOGO_BYTES, read(files, NFC_LOGO));
        }
    }

    @Test
    public void indexAndReadsWorkInJar() throws IOException {
        Path jar = tmp.getRoot().toPath().resolve("app.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            // Maven writes an entry for each directory
            for (String dir : List.of("common/", "common/logo/", "common/logo/ae_en/")) {
                out.putNextEntry(new JarEntry(dir));
                out.closeEntry();
            }
            put(out, "common/apecodes.txt", "0111Z\n0112Z".getBytes(StandardCharsets.UTF_8));
            put(out, NFD_LOGO, LOGO_BYTES);
        }

        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar.toUri().toURL()}, null)) {
            HelperCommon.CommonFiles files = new HelperCommon.CommonFiles(loader);
            assertTrue(files.has("common/apecodes.txt"));
            assertArrayEquals("0111Z\n0112Z".getBytes(StandardCharsets.UTF_8), read(files, "common/apecodes.txt"));
            assertArrayEquals(LOGO_BYTES, read(files, NFC_LOGO));
        }
    }

    @Test
    public void missingFileGivesExceptionWithItsName() throws IOException {
        Path root = tmp.newFolder("classes").toPath();
        Files.createDirectories(root.resolve("common"));
        try (URLClassLoader loader = new URLClassLoader(new URL[] {root.toUri().toURL()}, null)) {
            HelperCommon.CommonFiles files = new HelperCommon.CommonFiles(loader);
            FileNotFoundException e = assertThrows(FileNotFoundException.class,
                    () -> files.open("common/company/companies_ae_en.csv"));
            assertTrue(e.getMessage(), e.getMessage().contains("common/company/companies_ae_en.csv"));
        }
    }

    @Test
    public void missingCommonDirectoryGivesExceptionWithItsName() throws IOException {
        try (URLClassLoader loader = new URLClassLoader(new URL[] {tmp.newFolder("empty").toURI().toURL()}, null)) {
            FileNotFoundException e = assertThrows(FileNotFoundException.class,
                    () -> new HelperCommon.CommonFiles(loader));
            assertTrue(e.getMessage(), e.getMessage().contains("common/"));
        }
    }

    @Test
    public void dataFileWithoutRowsGivesExceptionWithItsName() {
        IllegalStateException e = assertThrows(IllegalStateException.class,
                () -> HelperCommon.requireRows(List.of(), "common/bank/fr.csv"));
        assertTrue(e.getMessage(), e.getMessage().contains("common/bank/fr.csv"));
        assertThrows(IllegalStateException.class, () -> HelperCommon.requireRows(null, "common/bank/fr.csv"));
    }

    private static void put(JarOutputStream out, String name, byte[] bytes) throws IOException {
        out.putNextEntry(new JarEntry(name));
        out.write(bytes);
        out.closeEntry();
    }

    private static byte[] read(HelperCommon.CommonFiles files, String name) throws IOException {
        try (InputStream in = files.open(name)) {
            return in.readAllBytes();
        }
    }
}
