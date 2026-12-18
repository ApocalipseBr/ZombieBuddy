package me.zed_0xff.zombie_buddy;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LauncherModTemplateTest {
    @Test
    void loadsInstalledWarmupModsWithProfileModsEvenWhenAsyncPreparationIsDisabled() {
        String profileProperty = "apocbr.launcher.mods";
        String warmupProperty = "apocbr.experimental.asyncLuaPreparation.modsToWarm";
        String enabledProperty = "apocbr.experimental.asyncLuaPreparation.enabled";
        String previousProfile = System.getProperty(profileProperty);
        String previousWarmup = System.getProperty(warmupProperty);
        String previousEnabled = System.getProperty(enabledProperty);
        try {
            System.setProperty(profileProperty, "ProfileMod");
            System.setProperty(warmupProperty, "WarmA; ProfileMod; Missing; WarmB;WarmA;;");
            System.setProperty(enabledProperty, "false");
            var available = new ArrayList<>(LauncherModTemplate.configuredModIds());
            LauncherModTemplate.addWarmupMods(available, id -> !id.equals("Missing"));
            assertEquals(List.of("ProfileMod", "WarmA", "WarmB"), available);
            assertEquals(List.of("ProfileMod"), LauncherModTemplate.configuredModIds());
        } finally {
            restoreProperty(profileProperty, previousProfile);
            restoreProperty(warmupProperty, previousWarmup);
            restoreProperty(enabledProperty, previousEnabled);
        }
    }

    private static void restoreProperty(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    @Test
    void putsStagedJavaModsWithSessionApprovalsFirstAndPreservesTheirOrder() {
        Path cache = Path.of("test-cache").toAbsolutePath();
        Path stage = LauncherModTemplate.stagedMods(cache);
        String local = cache.resolve("Workshop/Local Copy/Contents/mods/First").toString();
        String first = stage.resolve("First").toString();
        String second = stage.resolve("Second").toString();
        String unmanaged = stage.resolve("Unmanaged").toString();
        var folders = new ArrayList<>(List.of(local, unmanaged, second, first));
        String hash = "a".repeat(64);
        var trust = new LauncherModTrust("First:1:" + hash + ",Second:2:" + hash, List.of("First", "Second"));

        LauncherModTemplate.prioritizeStagedJavaMods(folders, cache, trust);
        assertEquals(List.of(second, first, local, unmanaged), folders);

        folders = new ArrayList<>(List.of(local, unmanaged, second, first));
        LauncherModTemplate.prioritizeStagedJavaMods(folders, cache, new LauncherModTrust("", List.of()));
        assertEquals(List.of(local, unmanaged, second, first), folders);
    }

    @Test
    void givesTemplateModsTheirRequiredOrderAndPreservesUserMods() {
        var saved = List.of("UserModA", "Viewpoint", "UserModB", "ZombieBuddy");

        assertEquals(List.of("ZombieBuddy", "Viewpoint", "PZVoxelStudioViewpoint", "UserModA", "UserModB"),
                LauncherModTemplate.mergeViewpointMods(saved));
        assertEquals(List.of("UserModA", "Viewpoint", "UserModB", "ZombieBuddy"), saved);
    }
}
