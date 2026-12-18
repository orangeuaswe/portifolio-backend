package com.portifolio.portifolio.dto;

public class RecentTrack
{
    private Track track;
    private String playedAt;
    public RecentTrack()
    {
    }
    public RecentTrack(Track track, String playedAt)
    {
        this.track = track;
        this.playedAt = playedAt;
    }
    public Track getTrack()
    {
        return track;
    }
    public void setTrack()
    {
        this.track = track;
    }
    public String getPlayedAt()
    {
        return playedAt;
    }
    public void setPlayedAt()
    {
        this.playedAt = playedAt;
    }


}
