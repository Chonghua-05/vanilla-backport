package net.vanillabackport.resource;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resource.AbstractFileResourcePack;
import net.minecraft.resource.ResourcePack;
import net.minecraft.resource.ResourceType;
import net.minecraft.resource.metadata.ResourceMetadataReader;
import net.minecraft.util.Identifier;
import net.vanillabackport.VanillaBackport;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Tiny self-contained resource pack exposing this mod's {@code assets/},
 * {@code data/} and {@code pack.mcmeta} to vanilla's resource/data pack
 * system. Fabric API's resource-loader module is deliberately not required.
 *
 * <p>Roots come from Fabric Loader's mod metadata ({@code getRootPaths()}):
 * directories in the development environment, the mod jar in production.
 */
public final class VanillaBackportResourcePack implements ResourcePack {
    private static final String PACK_NAME = "Vanilla Backport";

    private final Map<String, Path> fileEntries = new LinkedHashMap<>();
    private final Map<String, ZipEntryRef> zipEntries = new LinkedHashMap<>();
    private final List<ZipFile> zipFiles = new ArrayList<>();

    public VanillaBackportResourcePack() {
        FabricLoader.getInstance().getModContainer(VanillaBackport.MOD_ID).ifPresent(container -> {
            for (Path root : container.getRootPaths()) {
                try {
                    if (Files.isDirectory(root)) {
                        indexDirectory(root);
                    } else if (Files.isRegularFile(root)) {
                        indexZip(root);
                    }
                } catch (IOException e) {
                    VanillaBackport.LOGGER.warn("Failed to index mod resources from {}", root, e);
                }
            }
        });
    }

    private void indexDirectory(Path root) throws IOException {
        try (Stream<Path> stream = Files.walk(root)) {
            stream.filter(Files::isRegularFile).forEach(file -> {
                String relative = root.relativize(file).toString().replace('\\', '/');
                if (isExposed(relative)) {
                    fileEntries.putIfAbsent(relative, file);
                }
            });
        }
    }

    private void indexZip(Path root) throws IOException {
        ZipFile zip = new ZipFile(root.toFile());
        zipFiles.add(zip);
        var entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry entry = entries.nextElement();
            if (entry.isDirectory()) {
                continue;
            }
            String name = entry.getName();
            if (isExposed(name)) {
                zipEntries.putIfAbsent(name, new ZipEntryRef(zip, entry));
            }
        }
    }

    private static boolean isExposed(String path) {
        return path.equals("pack.mcmeta")
                || path.startsWith("assets/")
                || path.startsWith("data/");
    }

    private static String resourcePath(ResourceType type, Identifier id) {
        return type.getDirectory() + "/" + id.getNamespace() + "/" + id.getPath();
    }

    @Override
    public InputStream openRoot(String fileName) throws IOException {
        String path = normalize(fileName);
        Path file = fileEntries.get(path);
        if (file != null) {
            return Files.newInputStream(file);
        }
        ZipEntryRef zipEntry = zipEntries.get(path);
        if (zipEntry != null) {
            InputStream in = zipEntry.zip.getInputStream(zipEntry.entry);
            if (in != null) {
                return in;
            }
        }
        throw new FileNotFoundException(path);
    }

    private static String normalize(String path) {
        String result = path.replace('\\', '/');
        while (result.startsWith("/")) {
            result = result.substring(1);
        }
        return result;
    }

    @Override
    public InputStream open(ResourceType type, Identifier id) throws IOException {
        return openRoot(resourcePath(type, id));
    }

    @Override
    public Collection<Identifier> findResources(ResourceType type, String namespace, String path, int maxDepth, Predicate<String> pathFilter) {
        String prefix = type.getDirectory() + "/" + namespace + "/" + (path.isEmpty() ? "" : path + "/");
        Set<Identifier> result = new LinkedHashSet<>();
        List<String> keys = new ArrayList<>(fileEntries.keySet());
        keys.addAll(zipEntries.keySet());
        for (String key : keys) {
            if (!key.startsWith(prefix)) {
                continue;
            }
            String relative = key.substring(prefix.length());
            String fileName = relative.substring(relative.lastIndexOf('/') + 1);
            if (fileName.endsWith(".mcmeta") || !pathFilter.test(fileName)) {
                continue;
            }
            int depth = 0;
            for (int i = 0; i < relative.length(); i++) {
                if (relative.charAt(i) == '/') {
                    depth++;
                }
            }
            if (depth > maxDepth) {
                continue;
            }
            String identifierPath = path.isEmpty() ? relative : path + "/" + relative;
            try {
                result.add(new Identifier(namespace, identifierPath));
            } catch (Exception e) {
                VanillaBackport.LOGGER.warn("Skipping invalid resource path {}", key);
            }
        }
        return result;
    }

    @Override
    public boolean contains(ResourceType type, Identifier id) {
        String path = resourcePath(type, id);
        return fileEntries.containsKey(path) || zipEntries.containsKey(path);
    }

    @Override
    public Set<String> getNamespaces(ResourceType type) {
        String prefix = type.getDirectory() + "/";
        Set<String> namespaces = new HashSet<>();
        for (String key : fileEntries.keySet()) {
            addNamespace(prefix, key, namespaces);
        }
        for (String key : zipEntries.keySet()) {
            addNamespace(prefix, key, namespaces);
        }
        return namespaces;
    }

    private static void addNamespace(String prefix, String key, Set<String> namespaces) {
        if (!key.startsWith(prefix)) {
            return;
        }
        int slash = key.indexOf('/', prefix.length());
        if (slash > prefix.length()) {
            namespaces.add(key.substring(prefix.length(), slash));
        }
    }

    @Override
    public <T> T parseMetadata(ResourceMetadataReader<T> metaReader) throws IOException {
        try (InputStream in = openRoot("pack.mcmeta")) {
            return AbstractFileResourcePack.parseMetadata(metaReader, in);
        }
    }

    @Override
    public String getName() {
        return PACK_NAME;
    }

    @Override
    public void close() {
        for (ZipFile zip : zipFiles) {
            try {
                zip.close();
            } catch (IOException ignored) {
            }
        }
        zipFiles.clear();
    }

    private static final class ZipEntryRef {
        final ZipFile zip;
        final ZipEntry entry;

        ZipEntryRef(ZipFile zip, ZipEntry entry) {
            this.zip = zip;
            this.entry = entry;
        }
    }
}
