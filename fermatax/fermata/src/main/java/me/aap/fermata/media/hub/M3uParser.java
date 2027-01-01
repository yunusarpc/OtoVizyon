package me.aap.fermata.media.hub;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Reads an IPTV channel list ({@code .m3u} / {@code .m3u8}). */
public final class M3uParser {
	static final int MAX_CHANNELS = 2000;

	private M3uParser() {}

	/**
	 * @param source where the text came from: relative entries are resolved against it, and an HLS
	 *               stream playlist is returned as one channel playing the source itself.
	 */
	public static List<HubChannel> parse(String text, String source) {
		List<HubChannel> channels = new ArrayList<>();
		if (text.contains("#EXT-X-")) {
			channels.add(new HubChannel(nameOf(source), source));
			return channels;
		}

		String name = null;
		for (String line : text.split("\r?\n")) {
			line = line.replace("\uFEFF", "").trim();
			if (line.isEmpty()) continue;
			if (line.startsWith("#EXTINF")) {
				name = extInfName(line);
			} else if (line.charAt(0) != '#') {
				String url = resolve(source, line);
				if (url != null) {
					channels.add(new HubChannel(((name == null) || name.isEmpty()) ? nameOf(url) : name, url));
					if (channels.size() == MAX_CHANNELS) break;
				}
				name = null;
			}
		}
		return channels;
	}

	/** The title follows the first comma that is not inside a quoted attribute value. */
	private static String extInfName(String line) {
		boolean quoted = false;
		for (int i = 0; i < line.length(); i++) {
			char c = line.charAt(i);
			if (c == '"') quoted = !quoted;
			else if ((c == ',') && !quoted) return line.substring(i + 1).trim();
		}
		return null;
	}

	private static String resolve(String source, String entry) {
		try {
			URI uri = URI.create(entry.replace(" ", "%20"));
			if (!uri.isAbsolute()) uri = URI.create(source.replace(" ", "%20")).resolve(uri);
			String scheme = uri.getScheme();
			if (scheme == null) return null;
			scheme = scheme.toLowerCase(Locale.ROOT);
			// A downloaded list must not reach files or content providers on the phone
			return (scheme.equals("http") || scheme.equals("https") || scheme.startsWith("rtsp") ||
					scheme.startsWith("rtmp")) ? uri.toString() : null;
		} catch (IllegalArgumentException invalid) {
			return null;
		}
	}

	private static String nameOf(String url) {
		int query = url.indexOf('?');
		String path = (query < 0) ? url : url.substring(0, query);
		return path.substring(path.lastIndexOf('/') + 1);
	}
}
