package earth.terrarium.adastra.common.utils.radio;

import com.google.gson.JsonObject;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.teamresourceful.resourcefullib.common.utils.GsonHelpers;
import com.teamresourceful.resourcefullib.common.utils.WebUtils;
import earth.terrarium.adastra.AdAstra;
import earth.terrarium.adastra.common.config.AdAstraConfig;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

public class StationLoader {

    private static final Codec<List<StationInfo>> CODEC = RecordCodecBuilder.create(instance -> instance.group(
        StationInfo.CODEC.listOf().fieldOf("stations").forGetter(Function.identity())
    ).apply(instance, Function.identity()));

    private static final List<StationInfo> STATIONS = new ArrayList<>();

    public static void init() {
        JsonObject object = readLocalStations();
        if (object == null) {
            AdAstra.LOGGER.warn("Attempted to read custom stations list and failed - getting the default list instead.");
            object = WebUtils.getJson(AdAstraConfig.fallbackStationList);
        }

        if (object == null) return;
        STATIONS.clear();
        CODEC.parse(JsonOps.INSTANCE, object).result().ifPresent(STATIONS::addAll);
    }

    public static List<StationInfo> stations() {
        return STATIONS;
    }

    public static boolean hasStation(String url) {
        return STATIONS.stream().anyMatch(station -> station.url().equals(url));
    }

    @Nullable
    private static JsonObject readLocalStations() {
        String stationsFile = AdAstraConfig.stationList;
        if (stationsFile != null) {
            AdAstra.LOGGER.info("Loading stations from {}", stationsFile);
            // check: URL or local path ?
            if (stationsFile.startsWith("http")) {
                try {
                    // Since WebUtils's getJson returns the correct type, just... use it.
                    return WebUtils.getJson(stationsFile);
                } catch (Exception exception) {
                    AdAstra.LOGGER.error("Failed loading stations from URL {}", stationsFile, exception);
                    return null;
                }
            } else {
                String fileName = stationsFile.indexOf('/') == -1 ? stationsFile : stationsFile.substring(stationsFile.lastIndexOf('/') + 1);
                try {
                    return GsonHelpers.parseJson(Files.readString(Path.of(stationsFile))).orElse(null);
                } catch (Exception exception) {
                    AdAstra.LOGGER.error("Failed loading stations from {}", fileName, exception);
                    return null;
                }
            }
        }
        return null;
    }
}
