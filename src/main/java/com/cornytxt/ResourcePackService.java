/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.Gson
 *  com.google.gson.GsonBuilder
 *  com.google.gson.JsonArray
 *  com.google.gson.JsonElement
 *  com.google.gson.JsonObject
 *  com.google.gson.JsonParseException
 *  com.google.gson.JsonParser
 *  net.kyori.adventure.text.minimessage.MiniMessage
 *  org.bukkit.Bukkit
 *  org.bukkit.NamespacedKey
 *  org.bukkit.entity.Player
 *  org.bukkit.event.EventHandler
 *  org.bukkit.event.Listener
 *  org.bukkit.event.player.PlayerJoinEvent
 *  org.bukkit.plugin.Plugin
 */
package com.cornytxt;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitOption;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileAttribute;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import net.kyori.adventure.text.minimessage.MiniMessage;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;

final class ResourcePackService
implements Listener {
    private static final Gson JSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final Set<String> ESC_PACK_OVERRIDES = Set.of("assets/minecraft/font/default.json", "assets/minecraft/lang/en_us.json", "assets/minecraft/lang/vi_vn.json");
    private final CornyTxtPlugin plugin;
    private final CustomItemService customItemService;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private Path outputFile;
    private byte[] sha1;
    private HttpServer httpServer;
    private ExecutorService httpExecutor;

    ResourcePackService(CornyTxtPlugin plugin, CustomItemService customItemService) {
        this.plugin = plugin;
        this.customItemService = customItemService;
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    void generate() throws IOException {
        List<Path> assetFiles;
        Path dataFolder = this.plugin.getDataFolder().toPath();
        Path packFolder = dataFolder.resolve("pack");
        Path assetsFolder = packFolder.resolve("assets");
        Path generatedFolder = dataFolder.resolve("generated");
        this.outputFile = generatedFolder.resolve("CornyTxt-Resource-Pack.zip");
        Files.createDirectories(assetsFolder, new FileAttribute[0]);
        Files.createDirectories(generatedFolder, new FileAttribute[0]);
        int minFormat = this.plugin.getConfig().getInt("resource-pack.min-format", 64);
        int maxFormat = this.plugin.getConfig().getInt("resource-pack.max-format", 94);
        if (minFormat < 1 || maxFormat < minFormat) {
            throw new IllegalArgumentException("resource-pack format range is invalid");
        }
        String description = this.plugin.getConfig().getString("resource-pack.description", "CornyTxt Resource Pack");
        String formatMetadata = minFormat < 65 ? "\"pack_format\": %d,\n\"supported_formats\": [%d, %d],\n\"min_format\": %d,\n\"max_format\": %d\n".formatted(minFormat, minFormat, maxFormat, minFormat, maxFormat).strip() : "\"min_format\": %d,\n\"max_format\": %d\n".formatted(minFormat, maxFormat).strip();
        String metadata = "{\n  \"pack\": {\n    \"description\": \"%s\",\n    %s\n  }\n}\n".formatted(this.escapeJson(description), formatMetadata);
        TreeMap<String, byte[]> allAssets = new TreeMap<String, byte[]>(this.createItemModels(assetsFolder));
        try (Stream<Path> paths = Files.walk(assetsFolder, new FileVisitOption[0]);){
            assetFiles = paths.filter(x$0 -> Files.isRegularFile(x$0, new LinkOption[0])).sorted().toList();
        }
        for (Path assetFile : assetFiles) {
            String relativePath = assetsFolder.relativize(assetFile).toString().replace('\\', '/');
            String zipPath = "assets/" + relativePath;
            allAssets.putIfAbsent(zipPath, Files.readAllBytes(assetFile));
        }
        this.mergeBetterModelPack(allAssets);
        this.mergeEscMenuPack(allAssets);
        this.mergeCustomUiAssets(allAssets);
        Path temporaryFile = generatedFolder.resolve("CornyTxt-Resource-Pack.zip.tmp");
        try {
            try (OutputStream fileOutput = Files.newOutputStream(temporaryFile, new OpenOption[0]);
                 ZipOutputStream zip = new ZipOutputStream(fileOutput);){
                this.writeEntry(zip, "pack.mcmeta", metadata.getBytes(StandardCharsets.UTF_8));
                for (Map.Entry<String, byte[]> entry : allAssets.entrySet()) {
                    this.writeEntry(zip, (String)entry.getKey(), (byte[])entry.getValue());
                }
            }
            Files.move(temporaryFile, this.outputFile, StandardCopyOption.REPLACE_EXISTING);
        }
        finally {
            Files.deleteIfExists(temporaryFile);
        }
        String configuredSha1 = this.plugin.getConfig().getString("resource-pack.sha1", "").trim();
        if (configuredSha1.isEmpty()) {
            this.sha1 = this.calculateSha1(this.outputFile);
        } else {
            try {
                this.sha1 = HexFormat.of().parseHex(configuredSha1);
            }
            catch (IllegalArgumentException exception) {
                throw new IllegalArgumentException("resource-pack.sha1 must be a 40-character SHA-1 hex string", exception);
            }
            if (this.sha1.length != 20) {
                throw new IllegalArgumentException("resource-pack.sha1 must be a 40-character SHA-1 hex string");
            }
        }
        this.plugin.getLogger().info("Generated resource pack: " + String.valueOf(this.outputFile.toAbsolutePath()) + " (SHA-1 to send: " + HexFormat.of().formatHex(this.sha1) + ")");
        if (this.plugin.getConfig().getBoolean("resource-pack.send-on-join", false)) {
            this.validatePackUrl(this.getPackUrl());
        }
    }

    private void mergeEscMenuPack(Map<String, byte[]> assets) throws IOException {
        try (InputStream resource = this.plugin.getResource("CornyTxt-ESC-Catland-Dark-Blue.zip");){
            if (resource == null) {
                this.plugin.getLogger().warning("Optional resource pack CornyTxt-ESC-Catland-Dark-Blue.zip is missing; continuing without ESC menu assets.");
                return;
            }
            try (ZipInputStream zip = new ZipInputStream(resource);){
                ZipEntry entry;
                int mergedAssets = 0;
                while ((entry = zip.getNextEntry()) != null) {
                    String name = entry.getName();
                    if (entry.isDirectory() || !this.isEscMenuAsset(name)) continue;
                    if (name.contains("\\") || name.contains("/../") || name.endsWith("/..") || name.contains("/./") || name.endsWith("/.")) {
                        throw new IOException("Invalid asset path in bundled ESC resource pack: " + name);
                    }
                    byte[] content = zip.readAllBytes();
                    if (assets.containsKey(name) && name.startsWith("assets/cornytxt/textures/")) {
                        ++mergedAssets;
                        continue;
                    }
                    if (assets.containsKey(name) && !ESC_PACK_OVERRIDES.contains(name) && !ResourcePackService.isMergeableUiJson(name)) {
                        throw new IOException("ESC resource pack conflicts with existing asset: " + name);
                    }
                    assets.put(name, ResourcePackService.mergeUiJson(name, assets.get(name), content));
                    ++mergedAssets;
                }
                this.plugin.getLogger().info("Merged " + mergedAssets + " Catland ESC resource-pack assets.");
            }
        }
    }

    private void mergeCustomUiAssets(Map<String, byte[]> assets) throws IOException {
        List<Path> files;
        if (!this.plugin.getConfig().getBoolean("ui-customization.enabled", true)) {
            return;
        }
        Path dataFolder = this.plugin.getDataFolder().toPath().toAbsolutePath().normalize();
        String configuredDirectory = this.plugin.getConfig().getString("ui-customization.assets-directory", "ui");
        if (configuredDirectory == null || configuredDirectory.isBlank()) {
            throw new IllegalArgumentException("ui-customization.assets-directory cannot be blank");
        }
        Path uiFolder = dataFolder.resolve(configuredDirectory).normalize();
        if (!uiFolder.startsWith(dataFolder)) {
            throw new IllegalArgumentException("ui-customization.assets-directory must stay inside the plugin folder");
        }
        Path uiAssetsFolder = uiFolder.resolve("assets");
        Files.createDirectories(uiAssetsFolder, new FileAttribute[0]);
        try (Stream<Path> paths = Files.walk(uiAssetsFolder, new FileVisitOption[0]);){
            files = paths.filter(path -> !Files.isDirectory(path, LinkOption.NOFOLLOW_LINKS)).sorted().toList();
        }
        int mergedAssets = 0;
        for (Path file : files) {
            if (Files.isSymbolicLink(file) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) {
                throw new IOException("UI asset must be a regular file, not a symbolic link: " + String.valueOf(file));
            }
            String relativePath = uiAssetsFolder.relativize(file).toString().replace('\\', '/');
            if (relativePath.isBlank() || relativePath.startsWith("/") || relativePath.contains("../") || relativePath.equals("..") || relativePath.contains("\\") || relativePath.contains("/./")) {
                throw new IOException("Invalid custom UI asset path: " + relativePath);
            }
            String assetPath = "assets/" + relativePath;
            assets.put(assetPath, ResourcePackService.mergeUiJson(assetPath, assets.get(assetPath), Files.readAllBytes(file)));
            ++mergedAssets;
        }
        this.plugin.getLogger().info("Merged " + mergedAssets + " custom UI asset(s) from " + String.valueOf(uiFolder.toAbsolutePath()) + ".");
    }

    private static boolean isMergeableUiJson(String name) {
        return name.startsWith("assets/minecraft/lang/") && name.endsWith(".json") || name.equals("assets/minecraft/font/default.json");
    }

    private static byte[] mergeUiJson(String name, byte[] existing, byte[] replacement) throws IOException {
        if (existing == null || !ResourcePackService.isMergeableUiJson(name)) {
            return replacement;
        }
        try {
            JsonObject base = JsonParser.parseString((String)new String(existing, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject override = JsonParser.parseString((String)new String(replacement, StandardCharsets.UTF_8)).getAsJsonObject();
            if (name.startsWith("assets/minecraft/lang/")) {
                for (Map.Entry<String, JsonElement> entry : override.entrySet()) {
                    base.add((String)entry.getKey(), ((JsonElement)entry.getValue()).deepCopy());
                }
                return JSON.toJson((JsonElement)base).getBytes(StandardCharsets.UTF_8);
            }
            JsonArray providers = ResourcePackService.mergeFontProviders(base.getAsJsonArray("providers"), override.getAsJsonArray("providers"));
            base.add("providers", (JsonElement)providers);
            for (Map.Entry<String, JsonElement> entry : override.entrySet()) {
                if (((String)entry.getKey()).equals("providers")) continue;
                base.add((String)entry.getKey(), ((JsonElement)entry.getValue()).deepCopy());
            }
            return JSON.toJson((JsonElement)base).getBytes(StandardCharsets.UTF_8);
        }
        catch (JsonParseException | IllegalStateException | UnsupportedOperationException exception) {
            throw new IOException("Could not merge custom UI JSON asset: " + name, exception);
        }
    }

    private static JsonArray mergeFontProviders(JsonArray base, JsonArray override) {
        JsonArray merged = new JsonArray();
        HashSet<String> seen = new HashSet<String>();
        for (JsonArray providers : List.of(base == null ? new JsonArray() : base, override == null ? new JsonArray() : override)) {
            for (JsonElement provider : providers) {
                String serialized = JSON.toJson(provider);
                if (!seen.add(serialized)) continue;
                merged.add(provider.deepCopy());
            }
        }
        return merged;
    }

    private boolean isEscMenuAsset(String name) {
        return name.equals("assets/minecraft/font/default.json") || name.equals("assets/minecraft/lang/en_us.json") || name.equals("assets/minecraft/lang/vi_vn.json") || name.startsWith("assets/cornytxt/font/") || name.startsWith("assets/cornytxt/textures/");
    }

    private void mergeBetterModelPack(Map<String, byte[]> assets) throws IOException {
        Path betterModelPack = this.plugin.getDataFolder().toPath().getParent().resolve("BetterModel").resolve("build.zip");
        if (!Files.isRegularFile(betterModelPack, new LinkOption[0])) {
            if (this.plugin.getServer().getPluginManager().getPlugin("BetterModel") != null) {
                this.plugin.getLogger().warning("BetterModel build.zip was not found. After BetterModel finishes building its pack, run /cornytxt pack to include it.");
            }
            return;
        }
        int mergedAssets = 0;
        try (ZipFile zipFile = new ZipFile(betterModelPack.toFile());){
            Enumeration<? extends ZipEntry> entries = zipFile.entries();
            while (entries.hasMoreElements()) {
                ZipEntry entry = entries.nextElement();
                String name = entry.getName();
                if (entry.isDirectory() || !name.startsWith("assets/")) continue;
                if (name.contains("\\") || name.contains("/../") || name.endsWith("/..") || name.contains("/./") || name.endsWith("/.")) {
                    throw new IOException("Invalid asset path in BetterModel resource pack: " + name);
                }
                if (assets.containsKey(name)) {
                    throw new IOException("BetterModel resource pack conflicts with existing asset: " + name);
                }
                try (InputStream input = zipFile.getInputStream(entry);){
                    assets.put(name, input.readAllBytes());
                }
                ++mergedAssets;
            }
        }
        this.plugin.getLogger().info("Merged " + mergedAssets + " BetterModel resource-pack assets.");
    }

    void restartHttpServer() throws IOException {
        this.stopHttpServer();
        if (!this.plugin.getConfig().getBoolean("resource-pack.http-server.enabled", false)) {
            return;
        }
        String bindAddress = this.plugin.getConfig().getString("resource-pack.http-server.bind-address", "0.0.0.0");
        int port = this.plugin.getConfig().getInt("resource-pack.http-server.port", 8163);
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("resource-pack.http-server.port must be from 1 to 65535");
        }
        HttpServer server = HttpServer.create(new InetSocketAddress(bindAddress, port), 0);
        server.createContext("/CornyTxt-Resource-Pack.zip", this::handlePackRequest);
        this.httpExecutor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "CornyTxt-resource-pack");
            thread.setDaemon(true);
            return thread;
        });
        server.setExecutor(this.httpExecutor);
        server.start();
        this.httpServer = server;
        this.plugin.getLogger().info("Resource pack HTTP server listening on " + bindAddress + ":" + port);
    }

    void stopHttpServer() {
        if (this.httpServer != null) {
            this.httpServer.stop(0);
            this.httpServer = null;
        }
        if (this.httpExecutor != null) {
            this.httpExecutor.shutdownNow();
            this.httpExecutor = null;
        }
    }

    Path getOutputFile() {
        return this.outputFile;
    }

    String getSha1Hex() {
        return this.sha1 == null ? "" : HexFormat.of().formatHex(this.sha1);
    }

    void sendTo(Player player) {
        String url = this.getPackUrl();
        this.validatePackUrl(url);
        if (this.sha1 == null) {
            throw new IllegalStateException("Resource pack has not been generated");
        }
        boolean required = this.plugin.getConfig().getBoolean("resource-pack.required", false);
        String prompt = this.plugin.getConfig().getString("resource-pack.prompt", "<yellow>Server resource pack");
        player.setResourcePack(url, (byte[])this.sha1.clone(), PluginMessages.withPrefix(this.miniMessage.deserialize(prompt)), required);
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        if (!this.plugin.getConfig().getBoolean("resource-pack.send-on-join", false)) {
            return;
        }
        Bukkit.getScheduler().runTaskLater((Plugin)this.plugin, () -> this.sendTo(event.getPlayer()), 20L);
    }

    private Map<String, byte[]> createItemModels(Path assetsFolder) throws IOException {
        TreeMap<String, byte[]> generated = new TreeMap<String, byte[]>();
        for (Map.Entry<String, CustomItemService.ItemDefinition> item : this.customItemService.getItems().entrySet()) {
            Path textureFile;
            NamespacedKey itemModel = item.getValue().itemModel();
            if (itemModel == null) continue;
            NamespacedKey texture = item.getValue().texture();
            NamespacedKey modelFile = item.getValue().modelFile();
            String itemPath = itemModel.getKey();
            String modelPath = "item/" + itemPath;
            String modelResource = modelFile == null ? itemModel.getNamespace() + ":" + modelPath : modelFile.toString();
            String itemDefinition = "{\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"%s\"\n  }\n}\n".formatted(this.escapeJson(modelResource));
            if (modelFile != null) {
                Path modelFilePath = this.resolveAsset(assetsFolder, modelFile.getNamespace(), "models/" + modelFile.getKey() + ".json");
                if (!Files.isRegularFile(modelFilePath, new LinkOption[0])) {
                    throw new IllegalArgumentException("Missing configured model file for custom item '" + item.getKey() + "': " + String.valueOf(modelFilePath.toAbsolutePath()));
                }
            } else {
                String model = "{\n  \"parent\": \"minecraft:item/generated\",\n  \"textures\": {\n    \"layer0\": \"%s\"\n  }\n".formatted(this.escapeJson(texture.toString()));
                this.putGenerated(generated, itemModel.getNamespace() + "/models/" + modelPath + ".json", model);
            }
            this.putGenerated(generated, itemModel.getNamespace() + "/items/" + itemPath + ".json", itemDefinition);
            if (modelFile != null || Files.isRegularFile(textureFile = this.resolveAsset(assetsFolder, texture.getNamespace(), "textures/" + texture.getKey() + ".png"), new LinkOption[0])) continue;
            this.plugin.getLogger().warning("Missing texture for custom item '" + item.getKey() + "': " + String.valueOf(textureFile.toAbsolutePath()));
        }
        this.addCustomModelDataItemDefinitions(generated);
        return generated;
    }

    private void addCustomModelDataItemDefinitions(Map<String, byte[]> generated) {
        TreeMap<String, TreeMap<Integer, CustomItemService.ItemDefinition>> itemsByMaterial = new TreeMap<>();
        for (CustomItemService.ItemDefinition itemDefinition : this.customItemService.getItems().values()) {
            if (itemDefinition.customModelData() == null) continue;
            String materialName = itemDefinition.material().name().toLowerCase(Locale.ROOT);
            itemsByMaterial.computeIfAbsent(materialName, ignored -> new TreeMap<Integer, CustomItemService.ItemDefinition>()).put(itemDefinition.customModelData(), itemDefinition);
        }
        for (Map.Entry<String, TreeMap<Integer, CustomItemService.ItemDefinition>> entry : itemsByMaterial.entrySet()) {
            ArrayList<String> entries = new ArrayList<String>();
            for (Map.Entry<Integer, CustomItemService.ItemDefinition> itemEntry : entry.getValue().entrySet()) {
                NamespacedKey itemModel = itemEntry.getValue().itemModel();
                String modelResource = itemModel.getNamespace() + ":item/" + itemModel.getKey();
                entries.add("{\n  \"threshold\": %d,\n  \"model\": {\n    \"type\": \"minecraft:model\",\n    \"model\": \"%s\"\n  }\n}\n".formatted(itemEntry.getKey(), this.escapeJson(modelResource)).strip());
            }
            String materialName = (String)entry.getKey();
            String itemDefinition = "{\n  \"model\": {\n    \"type\": \"minecraft:range_dispatch\",\n    \"property\": \"minecraft:custom_model_data\",\n    \"index\": 0,\n    \"scale\": 1.0,\n    \"entries\": [\n      %s\n    ],\n    \"fallback\": {\n      \"type\": \"minecraft:model\",\n      \"model\": \"minecraft:item/%s\"\n    }\n  }\n}\n".formatted(String.join((CharSequence)",\n", entries), materialName);
            this.putGenerated(generated, "minecraft/items/" + materialName + ".json", itemDefinition);
        }
    }

    private Path resolveAsset(Path assetsFolder, String namespace, String relativePath) {
        Path resolved = assetsFolder.resolve(namespace).resolve(relativePath).normalize();
        if (!resolved.startsWith(assetsFolder)) {
            throw new IllegalArgumentException("Resource pack asset path escapes the assets folder");
        }
        return resolved;
    }

    private void putGenerated(Map<String, byte[]> generated, String path, String content) {
        int firstSlash = path.indexOf(47);
        if (firstSlash <= 0) {
            throw new IllegalArgumentException("Invalid generated asset path: " + path);
        }
        String namespace = path.substring(0, firstSlash);
        String assetPath = path.substring(firstSlash + 1);
        Path assetsFolder = this.plugin.getDataFolder().toPath().resolve("pack").resolve("assets");
        Path safePath = this.resolveAsset(assetsFolder, namespace, assetPath);
        String zipPath = "assets/" + assetsFolder.relativize(safePath).toString().replace('\\', '/');
        generated.put(zipPath, content.getBytes(StandardCharsets.UTF_8));
    }

    private String getPackUrl() {
        String url = this.plugin.getConfig().getString("resource-pack.url", "").trim();
        if (!url.isEmpty()) {
            return url;
        }
        return this.plugin.getConfig().getString("resource-pack.http-server.public-url", "").trim();
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private void handlePackRequest(HttpExchange exchange) throws IOException {
        try {
            if (!exchange.getRequestURI().getPath().equals("/CornyTxt-Resource-Pack.zip")) {
                exchange.sendResponseHeaders(404, -1L);
                return;
            }
            String method = exchange.getRequestMethod();
            if (!method.equals("GET") && !method.equals("HEAD")) {
                exchange.getResponseHeaders().set("Allow", "GET, HEAD");
                exchange.sendResponseHeaders(405, -1L);
                return;
            }
            if (this.outputFile == null || !Files.isRegularFile(this.outputFile, new LinkOption[0])) {
                exchange.sendResponseHeaders(503, -1L);
                return;
            }
            long fileSize = Files.size(this.outputFile);
            exchange.getResponseHeaders().set("Content-Type", "application/zip");
            exchange.getResponseHeaders().set("Content-Disposition", "inline; filename=\"CornyTxt-Resource-Pack.zip\"");
            exchange.getResponseHeaders().set("Cache-Control", "no-cache");
            if (method.equals("HEAD")) {
                exchange.getResponseHeaders().set("Content-Length", Long.toString(fileSize));
                exchange.sendResponseHeaders(200, -1L);
                return;
            }
            exchange.sendResponseHeaders(200, fileSize);
            try (OutputStream response = exchange.getResponseBody();
                 InputStream input = Files.newInputStream(this.outputFile, new OpenOption[0]);){
                input.transferTo(response);
            }
        }
        finally {
            exchange.close();
        }
    }

    private void writeEntry(ZipOutputStream zip, String path, byte[] bytes) throws IOException {
        zip.putNextEntry(new ZipEntry(path));
        zip.write(bytes);
        zip.closeEntry();
    }

    private byte[] calculateSha1(Path file) throws IOException {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-1");
            try (InputStream input = Files.newInputStream(file, new OpenOption[0]);){
                int read;
                byte[] buffer = new byte[8192];
                while ((read = input.read(buffer)) != -1) {
                    digest.update(buffer, 0, read);
                }
            }
            return digest.digest();
        }
        catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-1 is not available", exception);
        }
    }

    private void validatePackUrl(String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException("Set resource-pack.url before enabling send-on-join");
        }
        URI uri = URI.create(value);
        String scheme = uri.getScheme();
        if (uri.getHost() == null || scheme == null || !scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https")) {
            throw new IllegalArgumentException("resource-pack.url must be an HTTP or HTTPS URL");
        }
    }

    private String escapeJson(String value) {
        StringBuilder escaped = new StringBuilder();
        block9: for (int index = 0; index < value.length(); ++index) {
            char character = value.charAt(index);
            switch (character) {
                case '\"': {
                    escaped.append("\\\"");
                    continue block9;
                }
                case '\\': {
                    escaped.append("\\\\");
                    continue block9;
                }
                case '\b': {
                    escaped.append("\\b");
                    continue block9;
                }
                case '\f': {
                    escaped.append("\\f");
                    continue block9;
                }
                case '\n': {
                    escaped.append("\\n");
                    continue block9;
                }
                case '\r': {
                    escaped.append("\\r");
                    continue block9;
                }
                case '\t': {
                    escaped.append("\\t");
                    continue block9;
                }
                default: {
                    if (character < ' ') {
                        escaped.append(String.format("\\u%04x", character));
                        continue block9;
                    }
                    escaped.append(character);
                }
            }
        }
        return escaped.toString();
    }
}

