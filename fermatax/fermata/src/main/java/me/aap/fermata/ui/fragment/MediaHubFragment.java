package me.aap.fermata.ui.fragment;

import static android.view.ViewGroup.LayoutParams.MATCH_PARENT;
import static android.view.ViewGroup.LayoutParams.WRAP_CONTENT;

import android.Manifest;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import me.aap.fermata.FermataApplication;
import me.aap.fermata.R;
import me.aap.fermata.media.hub.HubChannel;
import me.aap.fermata.media.hub.HubPlayable;
import me.aap.fermata.media.hub.HubStations;
import me.aap.fermata.media.hub.M3uParser;
import me.aap.fermata.ui.activity.MainActivityDelegate;
import me.aap.utils.app.App;
import me.aap.utils.function.CheckedSupplier;
import me.aap.utils.pref.PreferenceStore.Pref;
import me.aap.utils.function.Supplier;

/** Live TV (M3U), Turkish radio and the music kept on the phone. */
public abstract class MediaHubFragment extends MainActivityFragment {
	public static final Pref<Supplier<String>> CUSTOM_M3U = Pref.s("XF_CUSTOM_M3U", "");
	private static final int EMERALD = 0xFF10B981;
	private static final int AMBER = 0xFFF59E0B;
	private static final int MAX_LIST_BYTES = 4 * 1024 * 1024;

	private HubPlayable.Kind kind;
	private List<HubPlayable> items = Collections.emptyList();
	private ArrayAdapter<String> adapter;
	private final List<Button> tabs = new ArrayList<>();
	private TextView status;
	private Button action;
	private int loadGeneration;

	private MediaHubFragment(HubPlayable.Kind kind) {
		this.kind = kind;
	}

	public static final class Tv extends MediaHubFragment {
		public Tv() {
			super(HubPlayable.Kind.TV);
		}

		@Override
		public int getFragmentId() {
			return R.id.tv_fragment;
		}
	}

	public static final class Radio extends MediaHubFragment {
		public Radio() {
			super(HubPlayable.Kind.RADIO);
		}

		@Override
		public int getFragmentId() {
			return R.id.radio_fragment;
		}
	}

	@Override
	public CharSequence getTitle() {
		return getResources().getString((getFragmentId() == R.id.tv_fragment) ?
				R.string.hub_tv : R.string.hub_radio_music);
	}

	@Override
	public boolean isVideoModeSupported() {
		return true;
	}

	@Nullable
	@Override
	public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
			@Nullable Bundle savedInstanceState) {
		Context ctx = inflater.getContext();
		LinearLayout root = new LinearLayout(ctx);
		root.setOrientation(LinearLayout.VERTICAL);
		root.setBackgroundColor(0xFF07090A);
		int pad = dp(ctx, 12);
		root.setPadding(pad, pad, pad, pad);

		LinearLayout bar = new LinearLayout(ctx);
		tabs.clear();
		addTab(bar, R.string.hub_tab_tv, HubPlayable.Kind.TV);
		addTab(bar, R.string.hub_tab_radio, HubPlayable.Kind.RADIO);
		addTab(bar, R.string.hub_tab_music, HubPlayable.Kind.MUSIC);
		root.addView(bar);

		status = new TextView(ctx);
		status.setTextColor(0xFFB0B8BF);
		status.setPadding(0, pad / 2, 0, pad / 2);
		root.addView(status);

		action = button(ctx);
		root.addView(action, new LinearLayout.LayoutParams(MATCH_PARENT, dp(ctx, 56)));

		ListView list = new ListView(ctx);
		adapter = new ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1) {
			@NonNull
			@Override
			public View getView(int position, @Nullable View convertView, @NonNull ViewGroup parent) {
				TextView v = (TextView) super.getView(position, convertView, parent);
				v.setTextColor(Color.WHITE);
				v.setTextSize(18);
				v.setMinHeight(dp(ctx, 60));
				v.setGravity(Gravity.CENTER_VERTICAL);
				return v;
			}
		};
		list.setAdapter(adapter);
		list.setOnItemClickListener((p, v, position, id) -> play(position));
		root.addView(list, new LinearLayout.LayoutParams(MATCH_PARENT, 0, 1));
		show(kind);
		return root;
	}

	@Override
	public void onDestroyView() {
		loadGeneration++;
		adapter = null;
		status = null;
		action = null;
		tabs.clear();
		super.onDestroyView();
	}

	@Override
	public void onHiddenChanged(boolean hidden) {
		super.onHiddenChanged(hidden);
		// The custom list or the permission may have changed while the page was hidden
		if (!hidden && (adapter != null)) show(kind);
	}

	private void addTab(LinearLayout bar, int title, HubPlayable.Kind tab) {
		Button b = button(bar.getContext());
		b.setText(title);
		b.setTag(tab);
		b.setOnClickListener(v -> show(tab));
		tabs.add(b);
		bar.addView(b, new LinearLayout.LayoutParams(0, dp(bar.getContext(), 56), 1));
	}

	private void show(HubPlayable.Kind tab) {
		kind = tab;
		loadGeneration++;
		int accent = (tab == HubPlayable.Kind.TV) ? EMERALD : AMBER;
		for (Button b : tabs) {
			boolean selected = b.getTag() == tab;
			b.setBackgroundTintList(ColorStateList.valueOf(selected ? accent : 0xFF1C2226));
			b.setTextColor(selected ? Color.BLACK : Color.WHITE);
		}
		action.setVisibility(View.GONE);
		action.setBackgroundTintList(ColorStateList.valueOf(accent));
		action.setTextColor(Color.BLACK);
		status.setText("");

		switch (tab) {
			case TV -> showTv();
			case RADIO -> setItems(HubStations.radio());
			case MUSIC -> showMusic();
		}
	}

	private void showTv() {
		setItems(HubStations.tv());
		String url = FermataApplication.get().getPreferenceStore().getStringPref(CUSTOM_M3U);
		if ((url == null) || url.trim().isEmpty()) return;
		String source = url.trim();
		status.setText(R.string.hub_loading);
		load(() -> download(source), custom -> {
			List<HubChannel> all = new ArrayList<>(custom);
			all.addAll(HubStations.tv());
			setItems(all);
			status.setText(custom.isEmpty() ? getString(R.string.hub_list_failed) : "");
		});
	}

	private void showMusic() {
		setItems(Collections.emptyList());
		MainActivityDelegate a = getActivityDelegate();
		Context ctx = a.getContext();
		String permission = (Build.VERSION.SDK_INT >= 33) ?
				Manifest.permission.READ_MEDIA_AUDIO : Manifest.permission.READ_EXTERNAL_STORAGE;

		if (ContextCompat.checkSelfPermission(ctx, permission) != PackageManager.PERMISSION_GRANTED) {
			if (a.isCarActivity()) {
				status.setText(R.string.hub_music_permission_car);
				return;
			}
			status.setText(R.string.hub_music_permission);
			action.setText(R.string.hub_allow);
			action.setVisibility(View.VISIBLE);
			action.setOnClickListener(v -> {
				int generation = loadGeneration;
				a.getAppActivity().checkPermissions(permission).onCompletion((r, e) ->
						a.getHandler().post(() -> {
							if ((generation == loadGeneration) &&
									(ContextCompat.checkSelfPermission(ctx, permission) ==
											PackageManager.PERMISSION_GRANTED)) {
								show(HubPlayable.Kind.MUSIC);
							}
						}));
			});
			return;
		}

		status.setText(R.string.hub_loading);
		Context app = ctx.getApplicationContext();
		load(() -> queryMusic(app), music -> {
			setItems(music);
			status.setText(music.isEmpty() ? getString(R.string.hub_no_music) : "");
			if (music.isEmpty()) return;
			action.setText(R.string.hub_shuffle);
			action.setVisibility(View.VISIBLE);
			action.setOnClickListener(v -> {
				List<HubChannel> shuffled = new ArrayList<>(music);
				Collections.shuffle(shuffled);
				setItems(shuffled);
				play(0);
			});
		});
	}

	/** Runs {@code task} in the background; the result is dropped if the page has moved on. */
	private void load(CheckedSupplier<List<HubChannel>, Throwable> task,
			java.util.function.Consumer<List<HubChannel>> consumer) {
		int generation = loadGeneration;
		App.get().execute(task).main(getActivityDelegate().getHandler()).onCompletion((r, e) -> {
			if (generation == loadGeneration) {
				consumer.accept((r != null) ? r : Collections.emptyList());
			}
		});
	}

	private void setItems(List<HubChannel> channels) {
		items = HubPlayable.create(getActivityDelegate().getLib(), channels, kind);
		adapter.clear();
		for (HubChannel c : channels) adapter.add(c.name);
	}

	private void play(int position) {
		if (position < items.size()) getActivityDelegate().getBody().playItem(items.get(position));
	}

	private static List<HubChannel> download(String source) throws IOException {
		String scheme = Uri.parse(source).getScheme();
		if (scheme == null) return Collections.emptyList();
		scheme = scheme.toLowerCase(Locale.ROOT);
		if (!scheme.equals("http") && !scheme.equals("https")) return Collections.emptyList();

		HttpURLConnection c = (HttpURLConnection) new URL(source).openConnection();
		c.setConnectTimeout(10000);
		c.setReadTimeout(15000);
		try (InputStream in = c.getInputStream()) {
			ByteArrayOutputStream out = new ByteArrayOutputStream();
			byte[] buf = new byte[8192];
			for (int n; (n = in.read(buf)) != -1; ) {
				out.write(buf, 0, n);
				// A live stream given as the list never ends
				if (out.size() > MAX_LIST_BYTES) return Collections.emptyList();
			}
			return M3uParser.parse(new String(out.toByteArray(), StandardCharsets.UTF_8),
					c.getURL().toString());
		} finally {
			c.disconnect();
		}
	}

	private static List<HubChannel> queryMusic(Context ctx) {
		List<HubChannel> music = new ArrayList<>();
		Uri content = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
		String[] columns = {MediaStore.Audio.Media._ID, MediaStore.Audio.Media.TITLE};
		try (Cursor c = ctx.getContentResolver().query(content, columns,
				MediaStore.Audio.Media.IS_MUSIC + " != 0", null,
				MediaStore.Audio.Media.TITLE + " COLLATE LOCALIZED")) {
			while ((c != null) && c.moveToNext()) {
				music.add(new HubChannel(c.getString(1),
						ContentUris.withAppendedId(content, c.getLong(0)).toString()));
			}
		}
		return music;
	}

	private static Button button(Context ctx) {
		Button b = new Button(ctx);
		b.setAllCaps(false);
		b.setTextSize(16);
		b.setLayoutParams(new ViewGroup.LayoutParams(MATCH_PARENT, WRAP_CONTENT));
		return b;
	}

	private static int dp(Context ctx, int value) {
		return Math.round(value * ctx.getResources().getDisplayMetrics().density);
	}
}
