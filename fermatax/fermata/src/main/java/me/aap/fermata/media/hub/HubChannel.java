package me.aap.fermata.media.hub;

/** A TV channel, radio station or music file of the media hub. */
public final class HubChannel {
	public final String name;
	public final String url;

	public HubChannel(String name, String url) {
		this.name = name;
		this.url = url;
	}
}
