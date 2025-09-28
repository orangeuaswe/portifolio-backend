package com.portifolio.portifolio.dto;

import com.fasterxml.jackson.annotation.JsonProperty;


public class NowPlayingResponse
{
    @JsonProperty("isPlaying")
    private boolean isPlaying;
    private String platform;
    private Track track;
    private long progress;

    public NowPlayingResponse()
    {

    }
    public NowPlayingResponse(boolean playing, String platform, Track track, long progress)
    {
        this.isPlaying = playing;
        this.platform = platform;
        this.track = track;
        this.progress = progress;
    }
    public static NowPlayingResponse empty()
    {
        return new NowPlayingResponse(false,null,null,0);
    }
    public boolean isPlaying()
    {
        return isPlaying;
    }

    public void setPlaying(boolean playing) {
        isPlaying = playing;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public Track getTrack() {
        return track;
    }

    public void setTrack(Track track) {
        this.track = track;
    }

    public long getProgress() {
        return progress;
    }

    public void setProgress(long progress) {
        this.progress = progress;
    }
}
