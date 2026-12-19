// dte:C6
package io.github.bubba8587.bubbas_totems_artifacts.thebeginning;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** The sky's data agrees with the code: white and starless at clock 0, the galaxy by the fade's end. */
class BeginningSkyTest {
	private static JsonObject read(String path) throws Exception {
		try (InputStream in = BeginningSkyTest.class.getResourceAsStream(path)) {
			assertNotNull(in, path);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	private static JsonArray keyframes(JsonObject timeline, String attribute) {
		return timeline.getAsJsonObject("tracks").getAsJsonObject("minecraft:visual/" + attribute).getAsJsonArray("keyframes");
	}

	@Test
	void timelineStartsWhiteAndEndsOnTheGalaxyAtTheFadesEnd() throws Exception {
		JsonObject timeline = read("/data/bubbas_totems_artifacts/timeline/beginning_sky.json");
		assertEquals("bubbas_totems_artifacts:finality_sky", timeline.get("clock").getAsString());
		assertTrue(!timeline.has("period_ticks"), "the sky timeline must not loop");
		int last = 0;
		for (String track : timeline.getAsJsonObject("tracks").keySet()) {
			JsonArray frames = timeline.getAsJsonObject("tracks").getAsJsonObject(track).getAsJsonArray("keyframes");
			assertEquals(0, frames.get(0).getAsJsonObject().get("ticks").getAsInt(), track + " starts at the white sky");
			last = Math.max(last, frames.get(frames.size() - 1).getAsJsonObject().get("ticks").getAsInt());
		}
		assertEquals(BeginningTuning.SKY_FADE_TICKS, last, "the galaxy is fully in at SKY_FADE_TICKS");

		assertEquals("#ffffff", keyframes(timeline, "sky_color").get(0).getAsJsonObject().get("value").getAsString());
		assertEquals("#ffffff", keyframes(timeline, "fog_color").get(0).getAsJsonObject().get("value").getAsString());
		JsonArray stars = keyframes(timeline, "star_brightness");
		assertEquals(0.0, stars.get(0).getAsJsonObject().get("value").getAsDouble());
		assertEquals(1.0, stars.get(stars.size() - 1).getAsJsonObject().get("value").getAsDouble());
	}

	@Test
	void dimensionUsesTheTimelineAndMatchesItsWhiteStart() throws Exception {
		JsonObject type = read("/data/bubbas_totems_artifacts/dimension_type/the_beginning.json");
		assertEquals("bubbas_totems_artifacts:beginning_sky", type.getAsJsonArray("timelines").get(0).getAsString());
		JsonObject attributes = type.getAsJsonObject("attributes");
		assertEquals("#ffffff", attributes.get("minecraft:visual/sky_color").getAsString());
		assertEquals("#ffffff", attributes.get("minecraft:visual/fog_color").getAsString());
		assertEquals(0.0, attributes.get("minecraft:visual/star_brightness").getAsDouble());
		float sun = attributes.get("minecraft:visual/sun_angle").getAsFloat();
		float moon = attributes.get("minecraft:visual/moon_angle").getAsFloat();
		assertTrue(sun > 270.0F && sun < 360.0F, "the sun stands in the eastern sky (shader packs light and shadow from it)");
		assertEquals(0.0F, Math.floorMod((int) (sun - moon), 360) - 180.0F, "the moon is opposite the sun, under the horizon");
		JsonObject biome = read("/data/bubbas_totems_artifacts/worldgen/biome/the_beginning.json");
		assertTrue(!biome.has("attributes") || !biome.getAsJsonObject("attributes").has("minecraft:visual/sky_color"),
				"the sky's colours live only in the dimension type and its timeline");
	}
}
