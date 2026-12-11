package com.diabolical.defaultgamerules;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.GameRules;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.fml.ModList;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class GameruleDefaults {

    private static final Logger LOGGER =
            LoggerFactory.getLogger(GameruleDefaults.class);

    private static final Path CONFIG_DIR =
            FMLPaths.CONFIGDIR.get().resolve(DiabolicalDefaultGamerules.MOD_ID);
    private static final Path CONFIG = CONFIG_DIR.resolve("config.toml");
    private static final Path GAMERULES_CONFIG = CONFIG_DIR.resolve("default_gamerules.toml");
    private static final Path LEGACY_CONFIG =
            FMLPaths.CONFIGDIR.get().resolve("diabolical_gamerule_defaults.toml");

    private static boolean syncDefaultsInOldWorld = false;
    private static boolean rainbowOnHover = false;
    private static boolean editorButtonTextAnimated = false;
    private static boolean autoSaveEditorChanges = true;
    private static boolean autoSyncChangedGamerules = false;
    private static int autoSaveEditorInterval = 30;
    private static boolean gameruleEditorButtonsVisible = true;
    private static boolean gameRuleDescriptionOnHover = false;
    private static String gameRuleDescriptionHoverKeybind = "key.keyboard.left.shift";
    private static int editorHeadersColor = 0x6DD5BB;
    private static int editorModHeadersColor = 0xFFD700;
    private static final Map<String, String> RULE_OWNERS = new ConcurrentHashMap<>();
    private static final Map<String, RuleApplier> RULE_APPLIERS = new HashMap<>();
    private static WorldRuleSnapshot worldRuleCache;
    private static final Map<String, String> LAST_EDITOR_OVERRIDES = new TreeMap<>();
    private static boolean worldCacheActive;

    private static final class WorldRuleSnapshot {
        private final Map<String, String> initialValues;
        private WorldRuleSnapshot(Map<String, String> values) {
            initialValues = new TreeMap<>(values);
        }
    }

    @FunctionalInterface
    private interface RuleApplier {
        boolean apply(ServerLevel level, String value, MinecraftServer server);
    }

    private GameruleDefaults() {}

    public static Path getConfigPath() { return CONFIG; }
    public static boolean shouldPromptOldWorlds() { return syncDefaultsInOldWorld; }
    public static boolean rainbowOnHover() { return rainbowOnHover; }
    public static boolean editorButtonTextAnimated() { return editorButtonTextAnimated; }
    public static boolean autoSaveEditorChanges() { return autoSaveEditorChanges; }
    public static boolean autoSyncChangedGamerules() { return autoSyncChangedGamerules; }
    public static int autoSaveEditorInterval() { return autoSaveEditorInterval; }
    public static boolean gameruleEditorButtonsVisible() { return gameruleEditorButtonsVisible; }
    public static boolean gameRuleDescriptionOnHover() { return gameRuleDescriptionOnHover; }
    public static String gameRuleDescriptionHoverKeybind() { return gameRuleDescriptionHoverKeybind; }
    public static void updateRuntimeGameRuleDescriptionHoverKeybind(String keybind) {
        gameRuleDescriptionHoverKeybind = keybind == null || keybind.isBlank() ? "key.keyboard.left.shift" : keybind;
    }
    public static synchronized void saveLocalGameRuleDescriptionHoverKeybind(String keybind) throws IOException {
        updateRuntimeGameRuleDescriptionHoverKeybind(keybind);
        Files.createDirectories(CONFIG_DIR);
        java.util.List<String> lines = Files.exists(CONFIG) ? new java.util.ArrayList<>(Files.readAllLines(CONFIG)) : new java.util.ArrayList<>();
        String setting = "gameRuleDescriptionHoverKeybind = \"" + gameRuleDescriptionHoverKeybind + "\"";
        boolean replaced = false;
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().startsWith("gameRuleDescriptionHoverKeybind")) {
                lines.set(i, setting);
                replaced = true;
                break;
            }
        }
        if (!replaced) {
            if (!lines.isEmpty() && !lines.getLast().isBlank()) lines.add("");
            lines.add("# Key to hold while hovering over a gamerule to show its description.");
            lines.add(setting);
        }
        writeAtomically(CONFIG, String.join(System.lineSeparator(), lines) + System.lineSeparator());
    }
    public static int editorHeadersColor() { return 0xFF000000 | editorHeadersColor; }
    public static void updateRuntimeEditorHeadersColor(int color) { editorHeadersColor = Math.max(0, Math.min(0xFFFFFF, color)); }
    public static int editorModHeadersColor() { return 0xFF000000 | editorModHeadersColor; }
    public static void updateRuntimeEditorModHeadersColor(int color) { editorModHeadersColor = Math.max(0, Math.min(0xFFFFFF, color)); }
    private static int parseModHeaderColor(String value) {
        try { return Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(value.trim().replace("#", "").replace("\"", ""), 16))); }
        catch (RuntimeException ignored) { return 0xFFD700; }
    }
    private static int parseHeaderColor(String value) {
        try { return Math.max(0, Math.min(0xFFFFFF, Integer.parseInt(value.trim().replace("#", "").replace("\"", ""), 16))); }
        catch (RuntimeException ignored) { return 0x6DD5BB; }
    }
    public static void updateRuntimeEditorButtonsVisible(boolean visible) { gameruleEditorButtonsVisible = visible; }
    public static void updateRuntimeMenuEffects(boolean rainbow, boolean animated) {
        rainbowOnHover = rainbow;
        editorButtonTextAnimated = animated;
    }

    public static synchronized String editorSnapshot() {
        Map<String, String> rules = getEditorGamerules();
        StringBuilder snapshot = new StringBuilder();
        snapshot.append("syncDefaultsInOldWorld=").append(syncDefaultsInOldWorld).append("\n");
        snapshot.append("rainbowOnHover=").append(rainbowOnHover).append("\n");
        snapshot.append("editorButtonTextAnimated=").append(editorButtonTextAnimated).append("\n");
        snapshot.append("autoSaveEditorChanges=").append(autoSaveEditorChanges).append("\n");
        snapshot.append("autoSyncChangedGamerules=").append(autoSyncChangedGamerules).append("\n");
        snapshot.append("autoSaveEditorInterval=").append(autoSaveEditorInterval).append("\n");
        snapshot.append("gameruleEditorButtonsVisible=").append(gameruleEditorButtonsVisible).append("\n");
        snapshot.append("gameRuleDescriptionOnHover=").append(gameRuleDescriptionOnHover).append("\n");
        snapshot.append("editorHeadersColor=").append(String.format("%06X", editorHeadersColor)).append("\n");
        snapshot.append("editorModHeadersColor=").append(String.format("%06X", editorModHeadersColor)).append("\n");
        rules.forEach((id, value) -> snapshot.append("rule:").append(id).append("=").append(value).append("\n"));
        return snapshot.toString();
    }

    public static synchronized void applyEditorSnapshot(String snapshot, MinecraftServer server) throws IOException {
        Map<String, String> previousOverrides = worldCacheActive
                ? new TreeMap<>(LAST_EDITOR_OVERRIDES) : new TreeMap<>(getEditorGamerules());
        if (server != null && !worldCacheActive) beginWorldSession(server);
        Map<String, String> values = new TreeMap<>();
        boolean sync = false, rainbow = false, animated = false, auto = true, autoSync = false, buttonsVisible = true, descriptionsOnHover = false;
        int interval = 30, headersColor = 0x6DD5BB, modHeadersColor = 0xFFD700;
        for (String line : snapshot.split("\n")) {
            int split = line.indexOf('=');
            if (split < 1) continue;
            String key = line.substring(0, split).trim();
            String value = line.substring(split + 1).trim();
            switch (key) {
                case "syncDefaultsInOldWorld" -> sync = Boolean.parseBoolean(value);
                case "rainbowOnHover", "rainbowOutlineOnHover" -> rainbow = Boolean.parseBoolean(value);
                case "editorButtonTextAnimated", "editorButtonTextGrowsAndShrinks" -> animated = Boolean.parseBoolean(value);
                case "autoSaveEditorChanges" -> auto = Boolean.parseBoolean(value);
                case "autoSyncChangedGamerules" -> autoSync = Boolean.parseBoolean(value);
                case "gameruleEditorButtonsVisible" -> buttonsVisible = Boolean.parseBoolean(value);
                case "gameRuleDescriptionOnHover" -> descriptionsOnHover = Boolean.parseBoolean(value);
                case "editorHeadersColor" -> headersColor = parseHeaderColor(value);
                case "editorModHeadersColor" -> modHeadersColor = parseModHeaderColor(value);
                case "autoSaveEditorInterval" -> {
                    try { interval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                    catch (NumberFormatException ignored) { interval = 30; }
                }
                default -> {
                    if (!key.startsWith("rule:")) continue;
                    String id = key.substring(5);
                    if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false") || value.matches("-?\\d+")) values.put(id, value);
                }
            }
        }
        Set<String> booleanRules = new HashSet<>();
        Set<String> integerRules = new HashSet<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                booleanRules.add(editorRuleId(key.getId()));
            }
            @Override public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                integerRules.add(editorRuleId(key.getId()));
            }
        });
        values.entrySet().removeIf(entry -> {
            String id = entry.getKey();
            String value = entry.getValue();
            boolean validId = id.matches("[a-z0-9_.-]+:[A-Za-z0-9/._-]+");
            boolean validBoolean = booleanRules.contains(id) && (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false"));
            boolean validInteger = integerRules.contains(id) && value.matches("-?\\d+");
            boolean validUnknown = !booleanRules.contains(id) && !integerRules.contains(id)
                    && (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false") || value.matches("-?\\d+"));
            return !validId || (!validBoolean && !validInteger && !validUnknown);
        });
        saveEditorConfig(values, sync, rainbow, animated, auto, autoSync, interval, buttonsVisible, descriptionsOnHover, headersColor, modHeadersColor);
        if (server != null && worldCacheActive) {
            if (autoSyncChangedGamerules) applyChangedEditorRules(server, previousOverrides, values);
            LAST_EDITOR_OVERRIDES.clear();
            LAST_EDITOR_OVERRIDES.putAll(values);
        }
    }

    /**
     * Applies configured overrides to a client-side GameRules instance.
     * Used by the New World gamerule editor so its controls display the
     * values that will be applied when the world is created.
     */
    public static void applyConfiguredValues(GameRules rules) {
        Map<String, String> configured = getEditorGamerules();
        if (configured.isEmpty()) return;

        Set<String> found = new HashSet<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key,
                                     GameRules.Type<GameRules.BooleanValue> type) {
                String id = editorRuleId(key.getId());
                found.add(id);
                String raw = configured.get(id);
                if (raw == null) return;
                if (!raw.equalsIgnoreCase("true") && !raw.equalsIgnoreCase("false")) {
                    LOGGER.warn("Invalid boolean value for gamerule {}", id);
                    return;
                }
                rules.getRule(key).set(Boolean.parseBoolean(raw), null);
            }

            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key,
                                     GameRules.Type<GameRules.IntegerValue> type) {
                String id = editorRuleId(key.getId());
                found.add(id);
                String raw = configured.get(id);
                if (raw == null) return;
                try {
                    rules.getRule(key).set(Integer.parseInt(raw), null);
                } catch (NumberFormatException exception) {
                    LOGGER.warn("Invalid integer value for gamerule {}", id);
                }
            }
        });

        configured.keySet().stream()
                .filter(id -> !found.contains(id))
                .forEach(id -> LOGGER.warn("Unknown gamerule in New World screen config: {}", id));
    }

    public static synchronized Map<String, String> getEditorGamerules() {
        try {
            Map<String, String> loaded = load();
            Map<String, String> ordered = new TreeMap<>(GameruleDefaults::compareRuleIds);
            ordered.putAll(loaded);
            return ordered;
        } catch (IOException exception) {
            LOGGER.error("Failed to read gamerule editor config!", exception);
            return new TreeMap<>();
        }
    }

    public static synchronized void saveEditorConfig(Map<String, String> gamerules,
            boolean syncOldWorlds, boolean rainbowOutline, boolean animatedText,
            boolean autoSave, boolean autoSync, int autoSaveInterval, boolean buttonsVisible, boolean descriptionsOnHover, int headersColor, int modHeadersColor) throws IOException {
        syncDefaultsInOldWorld = syncOldWorlds;
        rainbowOnHover = rainbowOutline;
        editorButtonTextAnimated = animatedText;
        autoSaveEditorChanges = autoSave;
        autoSyncChangedGamerules = autoSync;
        autoSaveEditorInterval = Math.max(1, Math.min(300, autoSaveInterval));
        gameruleEditorButtonsVisible = buttonsVisible;
        gameRuleDescriptionOnHover = descriptionsOnHover;
        editorHeadersColor = Math.max(0, Math.min(0xFFFFFF, headersColor));
        editorModHeadersColor = Math.max(0, Math.min(0xFFFFFF, modHeadersColor));
        saveConfig();
        saveGamerules(new TreeMap<>(gamerules));
    }

    public static void initialize() {
        try {
            Files.createDirectories(CONFIG_DIR);
            if (!Files.exists(CONFIG) && !Files.exists(GAMERULES_CONFIG) && Files.exists(LEGACY_CONFIG)) {
                Map<String, String> legacyRules = loadLegacy();
                saveConfig();
                saveGamerules(legacyRules);
                Path backup = LEGACY_CONFIG.resolveSibling(LEGACY_CONFIG.getFileName() + ".migrated");
                Files.move(LEGACY_CONFIG, backup, StandardCopyOption.REPLACE_EXISTING);
                LOGGER.info("Migrated legacy gamerule configuration to {}", CONFIG_DIR);
            } else {
                if (!Files.exists(CONFIG)) saveConfig();
                if (!Files.exists(GAMERULES_CONFIG)) saveGamerules(Map.of());
            }
            load();
        } catch (Exception exception) {
            LOGGER.error("Could not initialize default gamerules!", exception);
        }
    }

    /**
     * Reads grouped sections such as [gamerules.minecraft] and
     * [gamerules.some_mod]. The former [gamerules] format is also accepted
     * so existing installations retain their configured defaults.
     */
    private static Map<String, String> load() throws IOException {
        resetConfigDefaults();
        if (Files.exists(CONFIG)) {
            for (String original : Files.readAllLines(CONFIG)) {
                String line = original.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int separator = line.indexOf('=');
                if (separator < 0) continue;
                String option = line.substring(0, separator).trim();
                String value = unquote(line.substring(separator + 1).trim());
                readConfigOption(option, value);
            }
        }
        return Files.exists(GAMERULES_CONFIG)
                ? readGamerulesFile(GAMERULES_CONFIG) : new TreeMap<>();
    }

    private static void resetConfigDefaults() {
        syncDefaultsInOldWorld = false;
        rainbowOnHover = false;
        editorButtonTextAnimated = false;
        autoSaveEditorChanges = true;
        autoSyncChangedGamerules = false;
        autoSaveEditorInterval = 30;
        gameruleEditorButtonsVisible = true;
        gameRuleDescriptionOnHover = false;
        gameRuleDescriptionHoverKeybind = "key.keyboard.left.shift";
        editorHeadersColor = 0x6DD5BB;
        editorModHeadersColor = 0xFFD700;
    }

    private static void readConfigOption(String option, String value) {
        switch (option) {
            case "syncDefaultsInOldWorld" -> syncDefaultsInOldWorld = Boolean.parseBoolean(value);
            case "rainbowOnHover", "rainbowOutlineOnHover" -> rainbowOnHover = Boolean.parseBoolean(value);
            case "editorButtonTextAnimated", "editorButtonTextGrowsAndShrinks" -> editorButtonTextAnimated = Boolean.parseBoolean(value);
            case "autoSaveEditorChanges" -> autoSaveEditorChanges = Boolean.parseBoolean(value);
            case "autoSyncChangedGamerules" -> autoSyncChangedGamerules = Boolean.parseBoolean(value);
            case "gameruleEditorButtonsVisible" -> gameruleEditorButtonsVisible = Boolean.parseBoolean(value);
            case "gameRuleDescriptionOnHover" -> gameRuleDescriptionOnHover = Boolean.parseBoolean(value);
            case "gameRuleDescriptionHoverKeybind" -> gameRuleDescriptionHoverKeybind = value.isBlank() ? "key.keyboard.left.shift" : value;
            case "editorHeadersColor" -> editorHeadersColor = parseHeaderColor(value);
            case "editorModHeadersColor" -> editorModHeadersColor = parseModHeaderColor(value);
            case "autoSaveEditorInterval" -> {
                try { autoSaveEditorInterval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                catch (NumberFormatException ignored) { autoSaveEditorInterval = 30; }
            }
        }
    }

    private static Map<String, String> readGamerulesFile(Path file) throws IOException {
        Map<String, String> result = new TreeMap<>();
        String currentNamespace = null;
        for (String original : Files.readAllLines(file)) {
            String line = original.trim();
            if (line.isEmpty() || line.startsWith("#")) continue;
            if (line.startsWith("[") && line.endsWith("]")) {
                String section = line.substring(1, line.length() - 1).trim();
                if (section.equals("gamerules")) currentNamespace = "minecraft";
                else if (section.startsWith("gamerules.")) currentNamespace = section.substring("gamerules.".length());
                else currentNamespace = null;
                continue;
            }
            if (currentNamespace == null) continue;
            int separator = line.indexOf('=');
            if (separator < 0) continue;
            String key = unquote(line.substring(0, separator).trim());
            String value = unquote(line.substring(separator + 1).trim());
            if (value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false") || value.matches("-?\\d+")) {
                String id = key.contains(":") ? key : currentNamespace + ":" + key;
                result.put(id, value);
            } else {
                LOGGER.warn("Invalid value for gamerule {}: {}", key, value);
            }
        }
        return result;
    }

    private static Map<String, String> loadLegacy() throws IOException {
        Map<String, String> result = new TreeMap<>();
        String currentNamespace = null;
        syncDefaultsInOldWorld = false;
        rainbowOnHover = false;
        editorButtonTextAnimated = false;
        autoSaveEditorChanges = true;
        autoSyncChangedGamerules = false;
        autoSaveEditorInterval = 30;
        gameruleEditorButtonsVisible = true;
        editorHeadersColor = 0x6DD5BB;
        editorModHeadersColor = 0xFFD700;

        for (String original : Files.readAllLines(LEGACY_CONFIG)) {
            String line = original.trim();

            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }

            if (currentNamespace == null && line.contains("=")) {
                int optionSeparator = line.indexOf("=");
                String option = line.substring(0, optionSeparator).trim();
                String value = line.substring(optionSeparator + 1).trim();
                switch (option) {
                    case "syncDefaultsInOldWorld" -> syncDefaultsInOldWorld = Boolean.parseBoolean(value);
                    case "rainbowOnHover", "rainbowOutlineOnHover" -> rainbowOnHover = Boolean.parseBoolean(value);
                    case "editorButtonTextAnimated", "editorButtonTextGrowsAndShrinks" -> editorButtonTextAnimated = Boolean.parseBoolean(value);
                    case "autoSaveEditorChanges" -> autoSaveEditorChanges = Boolean.parseBoolean(value);
                    case "autoSyncChangedGamerules" -> autoSyncChangedGamerules = Boolean.parseBoolean(value);
                    case "gameruleEditorButtonsVisible" -> gameruleEditorButtonsVisible = Boolean.parseBoolean(value);
                    case "editorHeadersColor" -> editorHeadersColor = parseHeaderColor(value);
                    case "editorModHeadersColor" -> editorModHeadersColor = parseModHeaderColor(value);
                    case "autoSaveEditorInterval" -> {
                        try { autoSaveEditorInterval = Math.max(1, Math.min(300, Integer.parseInt(value))); }
                        catch (NumberFormatException ignored) { autoSaveEditorInterval = 30; }
                    }
                }
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                String section = line.substring(1, line.length() - 1).trim();
                if (section.equals("gamerules")) {
                    currentNamespace = "minecraft";
                } else if (section.startsWith("gamerules.")) {
                    currentNamespace = section.substring("gamerules.".length());
                } else {
                    currentNamespace = null;
                }
                continue;
            }

            if (currentNamespace == null) {
                continue;
            }

            int separator = line.indexOf('=');
            if (separator < 0) {
                continue;
            }

            String key = unquote(line.substring(0, separator).trim());
            String value = unquote(line.substring(separator + 1).trim());

            if (value.equalsIgnoreCase("true")
                    || value.equalsIgnoreCase("false")
                    || value.matches("-?\\d+")) {
                String id = key.contains(":") ? key : currentNamespace + ":" + key;
                result.put(id, value);
            } else {
                LOGGER.warn("Invalid value for gamerule {}: {}", key, value);
            }
        }

        return result;
    }

    private static String unquote(String value) {
        if (value.length() >= 2 && value.startsWith("\"") && value.endsWith("\"")) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    /**
     * Called by the GameRules.register mixin while a mod is registering a rule.
     * NeoForge's scan data maps each class back to the mod file that contains it,
     * avoiding unreliable CodeSource/JAR path comparisons.
     *
     * @return true when the class was matched to a unique owning mod.
     */
    public static boolean recordRuleOwner(String ruleName, Class<?> registeringClass) {
        try {
            ModList modList = ModList.get();
            if (modList == null) return false;

            String className = registeringClass.getName();
            for (var scanData : modList.getAllScanData()) {
                boolean containsClass = scanData.getClasses().stream()
                        .anyMatch(classData -> classData.clazz().getClassName().equals(className));
                if (!containsClass) continue;

                var modFiles = scanData.getIModInfoData();
                if (modFiles.size() != 1) {
                    LOGGER.warn("Cannot determine the owner of gamerule '{}' because class {} belongs to a file declaring {} mods.",
                            ruleName, className, modFiles.stream().mapToInt(info -> info.getMods().size()).sum());
                    return false;
                }

                var mods = modFiles.getFirst().getMods();
                if (mods.size() != 1) {
                    LOGGER.warn("Cannot determine the owner of gamerule '{}' because class {} belongs to a file declaring {} mods.",
                            ruleName, className, mods.size());
                    return false;
                }

                RULE_OWNERS.put(ruleName, mods.getFirst().getModId());
                return true;
            }
        } catch (Exception exception) {
            LOGGER.debug("Could not determine the registering mod for gamerule '{}'.", ruleName, exception);
        }
        return false;
    }

    /**
     * Only use an owner captured from the direct GameRules.register caller.
     * If registration did not come directly from a recognized mod class,
     * treat the rule as vanilla instead of guessing from its name.
     */
    public static String editorRuleId(String ruleName) {
        return RULE_OWNERS.getOrDefault(ruleName, "minecraft") + ":" + ruleName;
    }

    private static int compareRuleIds(String first, String second) {
        String firstMod = namespace(first), secondMod = namespace(second);
        if (firstMod.equals("minecraft") != secondMod.equals("minecraft")) {
            return firstMod.equals("minecraft") ? -1 : 1;
        }
        int modOrder = firstMod.compareTo(secondMod);
        return modOrder != 0 ? modOrder : path(first).compareTo(path(second));
    }

    private static String namespace(String id) {
        int separator = id.indexOf(':');
        return separator >= 0 ? id.substring(0, separator) : "minecraft";
    }

    private static String path(String id) {
        int separator = id.indexOf(':');
        return separator >= 0 ? id.substring(separator + 1) : id;
    }

    private static void saveConfig() throws IOException {
        Files.createDirectories(CONFIG_DIR);
        StringBuilder output = new StringBuilder();
        output.append("# Diabolical Default Gamerules - general configuration\n\n");
        output.append("# Ask before applying configured gamerules to existing worlds.\n");
        output.append("syncDefaultsInOldWorld = ").append(syncDefaultsInOldWorld).append("\n\n");
        output.append("# Rainbow hover effect for the editor button.\n");
        output.append("rainbowOnHover = ").append(rainbowOnHover).append("\n\n");
        output.append("# Animate the editor button text while hovered.\n");
        output.append("editorButtonTextAnimated = ").append(editorButtonTextAnimated).append("\n\n");
        output.append("# Automatically save editor changes after the configured interval.\n");
        output.append("autoSaveEditorChanges = ").append(autoSaveEditorChanges).append("\n\n");
        output.append("# Automatically sync saved gamerule changes to the active world.\n");
        output.append("autoSyncChangedGamerules = ").append(autoSyncChangedGamerules).append("\n\n");
        output.append("# Autosave interval in seconds (1-300).\n");
        output.append("autoSaveEditorInterval = ").append(autoSaveEditorInterval).append("\n\n");
        output.append("# Show the editor buttons in the main and pause menus.\n");
        output.append("gameruleEditorButtonsVisible = ").append(gameruleEditorButtonsVisible).append("\n\n");
        output.append("# If enabled, when you hover over gamerule in the list, you'll see it's description if available.\n");
        output.append("gameRuleDescriptionOnHover = ").append(gameRuleDescriptionOnHover).append("\n\n");
        output.append("# Key to hold while hovering over a gamerule to show its description.\n");
        output.append("gameRuleDescriptionHoverKeybind = \"").append(gameRuleDescriptionHoverKeybind).append("\"\n\n");
        output.append("# Hexadecimal color for editor headers.\n");
        output.append("editorHeadersColor = \"").append(String.format("%06X", editorHeadersColor)).append("\"\n\n");
        output.append("# Hexadecimal color for mod headers.\n");
        output.append("editorModHeadersColor = \"").append(String.format("%06X", editorModHeadersColor)).append("\"\n");
        writeAtomically(CONFIG, output.toString());
    }

    private static void saveGamerules(Map<String, String> values) throws IOException {
        Files.createDirectories(CONFIG_DIR);
        Map<String, Map<String, String>> grouped = new TreeMap<>((first, second) -> {
            if (first.equals("minecraft") != second.equals("minecraft")) return first.equals("minecraft") ? -1 : 1;
            return first.compareTo(second);
        });
        values.forEach((id, value) -> grouped.computeIfAbsent(namespace(id), ignored -> new TreeMap<>()).put(path(id), value));
        StringBuilder output = new StringBuilder("# Diabolical Default Gamerules - saved gamerule overrides\n");
        output.append("# Gamerules are grouped by their owning mod.\n");
        output.append("# Minecraft gamerules appear first.\n");
        if (grouped.isEmpty()) output.append("\n# No gamerules are currently saved.\n");
        grouped.forEach((modId, rules) -> {
            output.append("\n[gamerules.").append(modId).append("]\n");
            rules.forEach((key, value) -> output.append("\"").append(key).append("\" = ").append(value).append("\n"));
        });
        writeAtomically(GAMERULES_CONFIG, output.toString());
    }

    private static void writeAtomically(Path target, String content) throws IOException {
        Path temporary = target.resolveSibling(target.getFileName() + ".tmp");
        Files.writeString(temporary, content);
        try {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException exception) {
            Files.move(temporary, target, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    /** Capture the world's global gamerules once for this connected server session. */
    public static synchronized void beginWorldSession(MinecraftServer server) {
        if (worldCacheActive) return;
        worldCacheActive = true;
        worldRuleCache = new WorldRuleSnapshot(captureRules(server.overworld()));
        LAST_EDITOR_OVERRIDES.clear();
        LAST_EDITOR_OVERRIDES.putAll(getEditorGamerules());
    }

    /** Drop the single world snapshot when the last player leaves or the server stops. */
    public static synchronized void endWorldSession() {
        worldRuleCache = null;
        LAST_EDITOR_OVERRIDES.clear();
        worldCacheActive = false;
    }

    private static Map<String, String> captureRules(ServerLevel level) {
        Map<String, String> values = new TreeMap<>();
        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key, GameRules.Type<GameRules.BooleanValue> type) {
                String id = editorRuleId(key.getId());
                values.put(id, level.getGameRules().getRule(key).serialize());
                RULE_APPLIERS.putIfAbsent(id, (target, raw, server) -> {
                    if (!raw.equalsIgnoreCase("true") && !raw.equalsIgnoreCase("false")) return false;
                    GameRules.BooleanValue rule = target.getGameRules().getRule(key);
                    boolean desired = Boolean.parseBoolean(raw);
                    if (rule.get() != desired) rule.set(desired, server);
                    return true;
                });
            }
            @Override public void visitInteger(GameRules.Key<GameRules.IntegerValue> key, GameRules.Type<GameRules.IntegerValue> type) {
                String id = editorRuleId(key.getId());
                values.put(id, level.getGameRules().getRule(key).serialize());
                RULE_APPLIERS.putIfAbsent(id, (target, raw, server) -> {
                    try {
                        int desired = Integer.parseInt(raw);
                        GameRules.IntegerValue rule = target.getGameRules().getRule(key);
                        if (rule.get() != desired) rule.set(desired, server);
                        return true;
                    } catch (NumberFormatException ignored) { return false; }
                });
            }
        });
        return values;
    }

    private static void applyChangedEditorRules(MinecraftServer server, Map<String, String> previous, Map<String, String> updated) {
        Set<String> changedIds = new HashSet<>();
        changedIds.addAll(previous.keySet());
        changedIds.addAll(updated.keySet());
        changedIds.removeIf(id -> java.util.Objects.equals(previous.get(id), updated.get(id)));
        if (changedIds.isEmpty()) return;

        ServerLevel worldLevel = server.overworld();
        if (worldRuleCache == null) worldRuleCache = new WorldRuleSnapshot(captureRules(worldLevel));
        for (String id : changedIds) {
            String desired = updated.get(id);
            if (desired == null) desired = worldRuleCache.initialValues.get(id);
            if (desired == null) continue;
            if (setRuleValue(worldLevel, id, desired, server)) {
            }
        }
    }

    private static boolean setRuleValue(ServerLevel level, String targetId, String value, MinecraftServer server) {
        RuleApplier applier = RULE_APPLIERS.get(targetId);
        return applier != null && applier.apply(level, value, server);
    }

    /**
     * Applies configured overrides to the supplied world only. Returns the
     * number of gamerules whose values actually changed.
     */
    public static int apply(ServerLevel level) {
        Map<String, String> configured;
        try {
            configured = load();
        } catch (IOException exception) {
            LOGGER.error("Failed to read gamerule config!", exception);
            return 0;
        }

        if (configured.isEmpty()) {
            return 0;
        }

        Set<String> found = new HashSet<>();
        int[] changed = {0};
        GameRules rules = level.getGameRules();
        MinecraftServer server = level.getServer();

        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key,
                                     GameRules.Type<GameRules.BooleanValue> type) {
                String id = editorRuleId(key.getId());
                found.add(id);
                String configuredValue = configured.get(id);
                if (configuredValue == null) {
                    return;
                }

                if (!configuredValue.equalsIgnoreCase("true")
                        && !configuredValue.equalsIgnoreCase("false")) {
                    LOGGER.warn("Invalid boolean value for gamerule {}", id);
                    return;
                }

                boolean desired = Boolean.parseBoolean(configuredValue);
                GameRules.BooleanValue current = rules.getRule(key);
                if (current.get() != desired) {
                    current.set(desired, server);
                    changed[0]++;
                }
            }

            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key,
                                     GameRules.Type<GameRules.IntegerValue> type) {
                String id = editorRuleId(key.getId());
                found.add(id);
                String configuredValue = configured.get(id);
                if (configuredValue == null) {
                    return;
                }

                try {
                    int desired = Integer.parseInt(configuredValue);
                    GameRules.IntegerValue current = rules.getRule(key);
                    if (current.get() != desired) {
                        current.set(desired, server);
                        changed[0]++;
                    }
                } catch (NumberFormatException exception) {
                    LOGGER.warn("Invalid integer gamerule value for {}", id);
                }
            }
        });

        configured.keySet().stream()
                .filter(key -> !found.contains(key))
                .forEach(key -> LOGGER.warn("Unknown gamerule in config: {}", key));

        return changed[0];
    }

    /**
     * Removes every saved gamerule override while preserving other config settings.
     * Returns the number of saved overrides removed, or -1 if the config could not be reset.
     */
    public static int resetDefaults() {
        try {
            Map<String, String> configured = load();
            int removed = configured.size();
            saveGamerules(Map.of());
            return removed;
        } catch (IOException exception) {
            LOGGER.error("Failed to reset default gamerules!", exception);
            return -1;
        }
    }

    /**
     * Saves gamerules that differ from their registered startup defaults.
     */
    public static int saveDefaults(MinecraftServer server) {
        Map<String, String> changed = new TreeMap<>();
        GameRules defaults = new GameRules();
        GameRules current = server.overworld().getGameRules();

        GameRules.visitGameRuleTypes(new GameRules.GameRuleTypeVisitor() {
            @Override
            public void visitBoolean(GameRules.Key<GameRules.BooleanValue> key,
                                     GameRules.Type<GameRules.BooleanValue> type) {
                compare(key);
            }

            @Override
            public void visitInteger(GameRules.Key<GameRules.IntegerValue> key,
                                     GameRules.Type<GameRules.IntegerValue> type) {
                compare(key);
            }

            private void compare(GameRules.Key<?> key) {
                String startup = defaults.getRule(key).serialize();
                String actual = current.getRule(key).serialize();
                if (!startup.equals(actual)) {
                    changed.put(editorRuleId(key.getId()), actual);
                }
            }
        });

        try {
            saveGamerules(changed);
            return changed.size();
        } catch (IOException exception) {
            LOGGER.error("Failed to save default gamerules!", exception);
            return 0;
        }
    }
}
