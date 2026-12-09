package dev.ambershadow.cogfly.profile;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import dev.ambershadow.cogfly.Cogfly;
import dev.ambershadow.cogfly.asset.Assets;
import dev.ambershadow.cogfly.elements.profiles.ProfilesScreenElement;
import dev.ambershadow.cogfly.loader.ModData;
import dev.ambershadow.cogfly.util.GameUtils;
import dev.ambershadow.cogfly.util.swing.FrameManager;
import dev.ambershadow.cogfly.util.ModUtils;
import org.yaml.snakeyaml.DumperOptions;
import org.yaml.snakeyaml.Yaml;

import javax.swing.*;
import java.io.*;
import java.net.URI;
import java.net.URL;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.function.BiConsumer;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class ProfileManager {

    public static Profile baseGame;
    public static final List<Profile> profiles = new ArrayList<>();
    public static void createProfile(String name, String iconPath) {
        Path profile = Paths.get(Cogfly.settings.profileSavePath).resolve(name);
        try {
            Files.createDirectories(profile);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        GameUtils.downloadBepInEx(profile);
        Profile prof;
        if (iconPath.isEmpty()) {
            Icon icon = UIManager.getIcon("OptionPane.informationIcon");
            prof = new Profile(name, profile, null, icon);
        } else {
            Path source = Paths.get(iconPath);
            String fileName = source.getFileName().toString();
            int dot = fileName.lastIndexOf('.');
            String extension = (dot == -1) ? "" : fileName.substring(dot + 1);
            Path ia = profile.resolve("icon." + extension);
            prof = new Profile(name, profile, ia, new ImageIcon(iconPath));
            try {
                Files.copy(source, ia);
            } catch (IOException e) {
                throw new RuntimeException(e);
            }
        }
        profiles.add(prof);
        SwingUtilities.invokeLater(() -> {
            ProfilesScreenElement.queueRefresh();
            FrameManager.getOrCreate().getCurrentPage().reload();
        });
    }
    private static void deleteFolder(Path path) {
        try(Stream<Path> stream = Files.walk(path)) {
            stream
                    .sorted(Comparator.reverseOrder())
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            throw new RuntimeException(e);
                        }
                    });
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    public static void removeProfile(Profile profile) {
        if (profile == null)
            return;
        profiles.remove(profile);
        ProfilesScreenElement.queueRefresh();
        FrameManager.getOrCreate().getCurrentPage().reload();
        deleteFolder(profile.getPath());
    }

    public static void changeIcon(Profile profile, String iconPath) {
        String[] extensions = {"png", "jpeg", "jpg", "gif"};
        for (String extension : extensions) {
            Path existingIconPath = Paths.get(profile.getPath().toString()+"/icon."+extension);
            if (Files.exists(existingIconPath)) {
                try{
                    Files.delete(Path.of(profile.getPath().toString()+"/icon."+extension));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                break;
            }
        }
        if (iconPath.isEmpty()) {
            profile.setIcon(UIManager.getIcon("OptionPane.informationIcon"));
            return;
        }
        Path path = Paths.get(iconPath);
        String fileName = path.getFileName().toString();
        int dot = fileName.lastIndexOf('.');
        String extension = (dot == -1) ? "" : fileName.substring(dot + 1);
        try {
            Files.copy(path,
                    profile.getPath().resolve("icon." + extension));
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        profile.setIcon(new ImageIcon(iconPath));
    }

    public static synchronized void loadProfiles() {
        profiles.clear();
        List<String> paths = new ArrayList<>(Cogfly.settings.profileSources);
        paths.add(Cogfly.settings.profileSavePath);
        for (String m : paths) {
            Path path = Paths.get(m);
            if (!Files.exists(path))
                continue;
            try(Stream<Path> files = Files.list(path)) {
                for (Path file : files.toList()) {
                    if (Files.isHidden(file) || !Files.isDirectory(file) || !Files.exists(file.resolve("BepInEx")))
                        continue;
                    try {
                        Profile profile = loadProfile(file);
                        profile.refreshMods();
                        profiles.add(profile);
                    } catch (Exception e) {
                        Cogfly.logger.error("Failed to load profile {} at {}", path.getFileName(), file, e);
                    }
                }
            }
            catch (IOException e) {
                Cogfly.logger.error("Failed to load profile {}", path.getFileName(), e);
            }
        }
        baseGame = new Profile("Base Game", Paths.get(Cogfly.settings.gamePath), null, Assets.silksongIcon.getAsIcon());
        baseGame.refreshMods();
    }

    public static Profile loadProfile(Path path) {
        String[] extensions = {"png", "jpeg", "jpg", "gif"};
        ImageIcon icon = null;
        Path imagePath = null;
        for (String extension : extensions) {
            Path path2 = path.resolve("icon." + extension);
            if (Files.exists(path2)) {
                imagePath = path2;
                icon = new ImageIcon(path2.toString());
                break;
            }
        }
        Path data = path.resolve("cogfly_data.json");
        String gamePath = "";
        if (Files.exists(data)) {
            try(JsonReader reader = new JsonReader(Files.newBufferedReader(data))) {
                reader.beginObject();
                if (reader.nextName().equals("gamePath")) {
                    gamePath = reader.nextString();
                }
                reader.endObject();
            } catch (IOException e) {
                Cogfly.logger.error("Corrupt cogfly_data.json for profile {}", path.getFileName(), e);
            }
        }
        Profile profile = new Profile(path.getFileName().toString(), path.toAbsolutePath(), imagePath, icon);
        if (!gamePath.isEmpty())
            profile.setGamePath(Paths.get(gamePath).toString());
        Cogfly.logger.info("Read path {} for profile {}.", profile.getGamePath(), profile.getName());
        return profile;
    }

    public static void fromFile(Path path, BiConsumer<Profile, ModData[]> outdated) {
        try(ZipInputStream zis = new ZipInputStream(Files.newInputStream(path))) {
            fromZipStream(zis, outdated);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static void fromId(String id, BiConsumer<Profile, ModData[]> outdated) {
        if (id == null) return;
        try {
            URL url = URL.of(URI.create("https://thunderstore.io/api/experimental/legacyprofile/get/" + id + "/"), null);
            InputStream is = url.openStream();
            String content = new String(is.readAllBytes());
            content = content.replace("#r2modman", "");
            ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(
                    Base64.getMimeDecoder().decode(content)));
            is.close();
            fromZipStream(zis, outdated);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }
    @SuppressWarnings("unchecked")
    private static void fromZipStream(ZipInputStream zis,BiConsumer<Profile, ModData[]> outdated) {
        String r2xContent = "";
        String cogflyData = "";
        Map<String, byte[]> configData = new HashMap<>();
        Map<String, byte[]> manualData = new HashMap<>();
        try {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if (entry.isDirectory()) {
                    continue;
                }

                ByteArrayOutputStream buffer = new ByteArrayOutputStream();
                byte[] chunk = new byte[8192];
                int n;
                while ((n = zis.read(chunk)) != -1) {
                    buffer.write(chunk, 0, n);
                }
                byte[] data = buffer.toByteArray();
                Cogfly.logger.info("Read {} ({} bytes)", entry.getName(), data.length);
                if (entry.getName().equals("export.r2x"))
                    r2xContent = new String(data, StandardCharsets.UTF_8);
                if (entry.getName().equals("cogfly_data.json"))
                    cogflyData = new String(data, StandardCharsets.UTF_8);
                if (entry.getName().contains("config/"))
                    configData.put(entry.getName(), data);
                if (entry.getName().contains("manual/"))
                    manualData.put(entry.getName(), data);
                zis.closeEntry();
            }
        } catch (IOException e) {
            throw new RuntimeException(e);
        }

        Yaml yaml = new Yaml();
        if (r2xContent.isBlank())
            return;
        Map<String, Object> data = yaml.load(r2xContent);
        String profileName = (String) data.get("profileName");
        List<Map<String, Object>> mods =
                (List<Map<String, Object>>) data.get("mods");
        List<ModData> outdatedMods = new ArrayList<>();
        Profile profile = new Profile(profileName, Paths.get(Cogfly.settings.profileSavePath + "/" + profileName));
        String gamePath = "";
        if (!cogflyData.isEmpty())
            gamePath = JsonParser.parseString(cogflyData).getAsJsonObject().get("gamePath").getAsString();
        FrameManager.getOrCreate().setPage(FrameManager.CogflyPage.PROFILES,
                FrameManager.getOrCreate().profilesPageButton);
        if (Files.exists(profile.getPath())) {
            int result = JOptionPane.showConfirmDialog(FrameManager.getOrCreate().frame,
                    "A profile with this name in this location already exists. Would you like to overwrite it?", "Profile already exists.",
                    JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null);
            if (result != JOptionPane.YES_OPTION) {
                return;
            }
            deleteFolder(Paths.get(Cogfly.settings.profileSavePath).resolve(profileName));
            loadProfiles();
        }
        if (!gamePath.isEmpty())
            profile.setGamePath(Paths.get(gamePath).toString());
        try {
            Files.createDirectories(profile.getPath());
            if (!cogflyData.isEmpty())
                Files.writeString(profile.getPath().resolve("cogfly_data.json"), cogflyData);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        profiles.add(profile);
        GameUtils.downloadBepInEx(profile.getPath());
        mods.forEach(mod -> {
            String name = mod.get("name").toString();
            if (Cogfly.excludedMods.contains(name))
                return;
            Map<String, Integer> version = (Map<String, Integer>) mod.get("version");
            int major = version.get("major");
            int minor = version.get("minor");
            int patch = version.get("patch");
            String v = String.format("%d.%d.%d", major, minor, patch);
            ModData d = ModData.getModAtVersion(name, v);
            if (d != null) {
                if (d.isOutdated(profile)) {
                    outdatedMods.add(d);
                }
                ModUtils.downloadMod(d, profile, false, false);
            }
        });

        for (String key : configData.keySet()) {
            try {
                Files.copy(new ByteArrayInputStream(configData.get(key)), profile.getBepInExPath().resolve(key),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null, "Failed to install config: " + key);
            }
        }
            if (!manualData.isEmpty())
                try {
                    Files.createDirectories(profile.getPath().resolve("manual"));
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            for (String key : manualData.keySet()) {
                try {
                    Files.write(profile.getPath().resolve(key), manualData.get(key), StandardOpenOption.CREATE_NEW);
                    ModUtils.downloadManualMod(profile.getPath().resolve(key), profile, false);
                }
                catch (IOException e) {
                    JOptionPane.showMessageDialog(null, "Failed to install manual data: " + key);
                }
            }
            outdated.accept(profile, outdatedMods.toArray(ModData[]::new));
    }

    public static void toFile(Profile profile, Path path) {
        try {
            Files.write(path.resolve(profile.getName() + ".r2z"), toZip(profile));
        } catch (IOException ignored) {}
    }

    public static String toId(Profile profile) {
        byte[] data = toZip(profile);
        String base64 = Base64.getEncoder().encodeToString(data);
        base64 = "#r2modman\n" + base64;
        try(HttpClient client = HttpClient.newHttpClient()) {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create("https://thunderstore.io/api/experimental/legacyprofile/create/"))
                    .header("Content-Type", "application/octet-stream")
                    .POST(HttpRequest.BodyPublishers.ofString(base64))
                    .build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
            JsonObject json = JsonParser.parseString(response.body()).getAsJsonObject();
            return json.get("key").getAsString();
        } catch (IOException | InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    private static byte[] toZip(Profile profile) {
        Path config = profile.getBepInExPath().resolve("config/");

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("profileName", profile.getName());
        List<Map<String, Object>> mods = new ArrayList<>();

        Map<String, Object> pack = new LinkedHashMap<>();
        pack.put("name", "silksong_modding-BepInExPack_Silksong");
        Map<String, Integer> version = new LinkedHashMap<>();
        String[] v = GameUtils.latestPackVer.split("\\.");
        version.put("major", Integer.parseInt(v[0]));
        version.put("minor", Integer.parseInt(v[1]));
        version.put("patch", Integer.parseInt(v[2]));
        pack.put("version", version);
        pack.put("enabled", true);
        mods.add(pack);

        for (ModData data : profile.getInstalledMods()) {
            if (data.isManual())
                continue;
            Map<String, Object> mod = new LinkedHashMap<>();
            mod.put("name", data.getFullName());
            Map<String, Integer> ver = new LinkedHashMap<>();
            String[] vf = data.getVersionNumber().split("\\.");
            ver.put("major", Integer.parseInt(vf[0]));
            ver.put("minor", Integer.parseInt(vf[1]));
            ver.put("patch", Integer.parseInt(vf[2]));
            mod.put("enabled", data.isEnabled(profile));
            mod.put("version", ver);
            mods.add(mod);
        }
        root.put("mods", mods);
        DumperOptions options = new DumperOptions();
        options.setDefaultFlowStyle(DumperOptions.FlowStyle.BLOCK);
        options.setPrettyFlow(true);

        Yaml yaml = new Yaml(options);
        String r2xContent = yaml.dump(root).trim();

        try{
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            ZipOutputStream zos = new ZipOutputStream(bos);
            zipFolder(config, config.getFileName().toString(), zos);

            ZipEntry steamAppid = new ZipEntry("steam_appid.txt");
            zos.putNextEntry(steamAppid);
            byte[] bytes = "1030300".getBytes(StandardCharsets.UTF_8);
            zos.write(bytes, 0, bytes.length);
            zos.closeEntry();

            ZipEntry r2xC = new ZipEntry("export.r2x");
            zos.putNextEntry(r2xC);
            byte[] b = r2xContent.getBytes(StandardCharsets.UTF_8);
            zos.write(b, 0, b.length);
            zos.closeEntry();

            if (Files.exists(profile.getPath().resolve("cogfly_data.json"))) {
                ZipEntry dat = new ZipEntry("cogfly_data.json");
                zos.putNextEntry(dat);
                byte[] a = Files.readAllBytes(profile.getPath().resolve("cogfly_data.json"));
                zos.write(a, 0, a.length);
                zos.closeEntry();
            }


            if (Files.exists(profile.getBepInExPath().resolve("manual"))) {
                zipFolder(profile.getBepInExPath().resolve("manual"), "manual", zos);
            }



            zos.finish();
            zos.close();
            return bos.toByteArray();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    private static void zipFolder(Path folder, String parentFolder, ZipOutputStream zos) throws IOException {
        Stream<Path> files = Files.list(folder);
        for (Path path : files.toList()) {
            if (Files.isDirectory(path)) {
                String dirEntryName = parentFolder + "/" + path.getFileName() + "/";
                zos.putNextEntry(new ZipEntry(dirEntryName));
                zos.closeEntry();
                zipFolder(path, parentFolder + "/" + path.getFileName(), zos);
            } else {
                try (InputStream fis = Files.newInputStream(path)) {
                    String zipEntryName = parentFolder + "/" + path.getFileName() + "/";
                    zos.putNextEntry(new ZipEntry(zipEntryName));
                    byte[] buffer = new byte[1024];
                    int length;
                    while ((length = fis.read(buffer)) >= 0) {
                        zos.write(buffer, 0, length);
                    }
                    zos.closeEntry();
                }
            }
        }
    }
}