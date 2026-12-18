package com.portifolio.portifolio.controller;

import com.portifolio.portifolio.dto.NowPlayingResponse;
import com.portifolio.portifolio.dto.RecentTrack;
import com.portifolio.portifolio.service.SpotifyService;
import org.apache.coyote.Response;
import org.springframework.web.bind.annotation.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins={"http://localhost:3000","https://deveram.guru","https://www.deveram.guru","https://deveram.nyc","https://www.deveram.nyc"})
public class NowPlayingController
{
    @Autowired
    private SpotifyService spotifyService;

    @GetMapping("/now-playing")
    public ResponseEntity<NowPlayingResponse> getCurrentTrack()
    {
        try{
            NowPlayingResponse nowPlayingResponse = spotifyService.getCurrentTrack();
            return ResponseEntity.ok(nowPlayingResponse != null ? nowPlayingResponse : NowPlayingResponse.empty());
        }
        catch (Exception ex)
        {
            System.err.println("Error fetching current track: "+ex.getMessage());
            return ResponseEntity.ok(NowPlayingResponse.empty());
        }
    }
    @GetMapping("/recently-played")
    public ResponseEntity<List<RecentTrack>> getRecentlyPlayed()
    {
        return ResponseEntity.ok(spotifyService.getRecentlyPlayed());
    }
}
