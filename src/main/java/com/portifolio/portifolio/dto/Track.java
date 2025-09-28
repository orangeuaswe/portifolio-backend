package com.portifolio.portifolio.dto;

import java.util.List;
public class Track
{
    private String name;
    private List<String> artists;
    private String album;
    private String albumArt;
    private long duration;
    private String externalUrl;

    public Track()
    {

    }

    public Track(String name, List<String> artists, String album, String albumArt, long duration, String externalUrl)
    {
        this.name = name;
        this.artists = artists;
        this.album = album;
        this.albumArt = albumArt;
        this.duration = duration;
        this.externalUrl = externalUrl;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public List<String> getArtists() {
        return artists;
    }

    public void setArtists(List<String> artists) {
        this.artists = artists;
    }

    public String getAlbum() {
        return album;
    }

    public void setAlbum(String album) {
        this.album = album;
    }

    public String getAlbumArt() {
        return albumArt;
    }

    public void setAlbumArt(String albumArt) {
        this.albumArt = albumArt;
    }

    public long getDuration() {
        return duration;
    }

    public void setDuration(long duration) {
        this.duration = duration;
    }

    public String getExternalUrl() {
        return externalUrl;
    }

    public void setExternalUrl(String externalUrl) {
        this.externalUrl = externalUrl;
    }
}
