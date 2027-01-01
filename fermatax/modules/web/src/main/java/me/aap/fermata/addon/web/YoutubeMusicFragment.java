package me.aap.fermata.addon.web;

import android.content.Context;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.Keep;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import me.aap.fermata.media.service.WebAudioKeepAliveService;

/** music.youtube.com in its own tab, which keeps playing in the background. */
@Keep
public class YoutubeMusicFragment extends WebBrowserFragment {
	private static final String URL = "https://music.youtube.com";
	private Context appContext;

	@Override
	public int getFragmentId() {
		return me.aap.fermata.R.id.youtube_music_fragment;
	}

	@Override
	public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
		super.onViewCreated(view, savedInstanceState);
		appContext = view.getContext().getApplicationContext();
		WebAudioKeepAliveService.start(appContext);
	}

	@Override
	public void onDestroyView() {
		if (appContext != null) WebAudioKeepAliveService.stop(appContext);
		super.onDestroyView();
	}

	@NonNull
	@Override
	protected String getInitialUrl(@NonNull WebBrowserAddon addon) {
		return URL;
	}
}
