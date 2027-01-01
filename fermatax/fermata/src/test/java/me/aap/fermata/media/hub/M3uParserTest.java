package me.aap.fermata.media.hub;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.util.List;

public class M3uParserTest {
	private static final String SOURCE = "https://example.org/lists/tv.m3u";

	@Test
	public void readsNamesAndResolvesRelativeEntries() {
		List<HubChannel> c = M3uParser.parse("\uFEFF#EXTM3U\r\n" +
				"#EXTINF:-1 group-title=\"Haber, Spor\",Kanal 1\r\nhttp://a.example/1.m3u8\r\n" +
				"live/2.m3u8\r\n", SOURCE);
		assertEquals(2, c.size());
		assertEquals("Kanal 1", c.get(0).name);
		assertEquals("2.m3u8", c.get(1).name);
		assertEquals("https://example.org/lists/live/2.m3u8", c.get(1).url);
	}

	@Test
	public void hlsStreamIsOneChannel() {
		List<HubChannel> c = M3uParser.parse("#EXTM3U\n#EXT-X-VERSION:3\nseg1.ts\n", SOURCE);
		assertEquals(1, c.size());
		assertEquals(SOURCE, c.get(0).url);
	}

	@Test
	public void dropsLocalEntries() {
		assertEquals(0, M3uParser.parse("file:///sdcard/a.mp4\ncontent://media/1\n", SOURCE).size());
	}
}
