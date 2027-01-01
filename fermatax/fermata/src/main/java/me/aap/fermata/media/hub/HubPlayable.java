package me.aap.fermata.media.hub;

import static me.aap.utils.async.Completed.completed;
import static me.aap.utils.security.SecurityUtils.md5;

import android.net.Uri;
import android.support.v4.media.MediaMetadataCompat;

import androidx.annotation.NonNull;

import java.util.ArrayList;
import java.util.List;

import me.aap.fermata.media.engine.MetadataBuilder;
import me.aap.fermata.media.lib.ExtRoot;
import me.aap.fermata.media.lib.MediaLib;
import me.aap.fermata.media.lib.PlayableItemBase;
import me.aap.utils.async.FutureSupplier;
import me.aap.utils.resource.Rid;
import me.aap.utils.vfs.generic.GenericFileSystem;

/** An entry of a media hub list; next / previous walk that list. */
public final class HubPlayable extends PlayableItemBase {
	public enum Kind {TV, RADIO, MUSIC}

	private final Kind kind;
	private final String name;
	private final List<HubPlayable> list;

	private HubPlayable(MediaLib.BrowsableItem root, HubChannel c, Kind kind, List<HubPlayable> list) {
		super("hub://" + kind + '/' + md5(c.url), root,
				GenericFileSystem.getInstance().create(Rid.create(Uri.parse(c.url))));
		this.kind = kind;
		this.name = c.name;
		this.list = list;
	}

	public static List<HubPlayable> create(MediaLib lib, List<HubChannel> channels, Kind kind) {
		ExtRoot root = new ExtRoot("hub_" + kind, lib);
		List<HubPlayable> list = new ArrayList<>(channels.size());
		for (HubChannel c : channels) list.add(new HubPlayable(root, c, kind, list));
		return list;
	}

	@NonNull
	@Override
	public String getName() {
		return name;
	}

	@Override
	public boolean isVideo() {
		return kind == Kind.TV;
	}

	@Override
	public boolean isExternal() {
		return true;
	}

	@Override
	public boolean isRecentEligible() {
		return false;
	}

	@Override
	public boolean isStream() {
		return kind != Kind.MUSIC;
	}

	@Override
	public boolean isLiveStream() {
		return kind != Kind.MUSIC;
	}

	@Override
	public boolean isSeekable() {
		return kind == Kind.MUSIC;
	}

	@Override
	public String getOrigId() {
		return getId();
	}

	@NonNull
	@Override
	public FutureSupplier<MediaLib.PlayableItem> getPlayable(boolean next) {
		int size = list.size();
		return completed(list.get((list.indexOf(this) + (next ? 1 : size - 1)) % size));
	}

	@NonNull
	@Override
	protected FutureSupplier<MediaMetadataCompat> loadMeta() {
		MetadataBuilder b = new MetadataBuilder();
		b.putString(MediaMetadataCompat.METADATA_KEY_TITLE, name);
		return buildMeta(b);
	}
}
