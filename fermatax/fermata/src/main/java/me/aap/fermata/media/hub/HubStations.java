package me.aap.fermata.media.hub;

import java.util.List;

/** Built-in Turkish national TV channels and radio stations (the broadcasters may move them). */
public final class HubStations {
	private HubStations() {}

	public static List<HubChannel> tv() {
		return List.of(
				trt("TRT 1", "tv-trt1"),
				trt("TRT 2", "tv-trt2"),
				trt("TRT Haber", "tv-trthaber"),
				trt("TRT Spor", "tv-trtspor1"),
				trt("TRT Belgesel", "tv-trtbelgesel"),
				trt("TRT Çocuk", "tv-trtcocuk"),
				trt("TRT Müzik", "tv-trtmuzik"),
				trt("TRT Avaz", "tv-trtavaz"));
	}

	public static List<HubChannel> radio() {
		return List.of(
				trt("TRT Radyo 1", "radio-trt1"),
				trt("TRT FM", "radio-trtfm"),
				trt("TRT Radyo 3", "radio-trtradyo3"),
				trt("TRT Türkü", "radio-trtturku"),
				trt("TRT Nağme", "radio-trtnagme"),
				new HubChannel("Power FM", "https://listen.powerapp.com.tr/powerfm/mpeg/icecast.audio"),
				new HubChannel("Power Türk", "https://listen.powerapp.com.tr/powerturk/mpeg/icecast.audio"));
	}

	private static HubChannel trt(String name, String host) {
		return new HubChannel(name, "https://" + host + ".medya.trt.com.tr/master.m3u8");
	}
}
