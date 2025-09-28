package com.portifolio.portifolio.service;

import com.portifolio.portifolio.dto.NowPlayingResponse;
import com.portifolio.portifolio.dto.Track;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;

@Service
public class SpotifyService
{
    @Value("${spotify.client-id}")
    private String clientId;
    @Value("${spotify.client-secret}")
    private String clientSecret;
    @Value("${spotify.refresh-token}")
    private String refreshToken;
    private String accessToken;
    private LocalDateTime tokenExpiry;
    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    public NowPlayingResponse getCurrentTrack()
    {
        try{
            ensureValidAccessToken();
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            HttpEntity<String>entity = new HttpEntity<>(headers);
            ResponseEntity<String> response = restTemplate.exchange(
                    "https://api.spotify.com/v1/me/player/currently-playing",
                    HttpMethod.GET, entity, String.class
            );
            if(response.getStatusCode()==HttpStatus.NO_CONTENT || response.getBody() == null)
            {
                return NowPlayingResponse.empty();
            }
            JsonNode data = objectMapper.readTree(response.getBody());
            boolean isPlaying = data.path("is_playing").asBoolean(false);
            if(!isPlaying)
            {
                return NowPlayingResponse.empty();
            }
            JsonNode item = data.path("item");
            if(item.isMissingNode())
            {
                return NowPlayingResponse.empty();
            }
            String trackName = item.path("name").asText();
            List<String> artists = new ArrayList<>();
            JsonNode artistsNode = item.path("artists");
            for(JsonNode artist :  artistsNode)
            {
                artists.add(artist.path("name").asText());
            }

            JsonNode album = item.path("album");
            String albumName = item.path("name").asText();
            String albumArt = null;
            JsonNode images = album.path("images");
            if(images.isArray() && images.size() > 0)
            {
                albumArt = images.get(0).path("url").asText();
            }

            long duration = item.path("duration_ms").asLong();
            long progress = item.path("progress_ms").asLong();

            String externalUrl = null;
            JsonNode externalUrls = item.path("external_url");
            if(!externalUrls.isMissingNode())
            {
                externalUrl = externalUrls.path("spotify").asText();
            }

            Track track = new Track(trackName, artists, albumName, albumArt, progress, externalUrl);
            return new NowPlayingResponse(true,"Spotify", track, progress);
        } catch (Exception e) {
            System.err.println("Error in SpotifyService " + e.getMessage());
            return NowPlayingResponse.empty();
        }
    }
    private void ensureValidAccessToken() throws Exception
    {
        if(accessToken == null || tokenExpiry == null || LocalDateTime.now().isAfter(tokenExpiry))
        {
            refreshAccessToken();
        }
    }
    private void refreshAccessToken() throws Exception
    {
        String auth = Base64.getEncoder().encodeToString((clientId + ":" + clientSecret).getBytes());
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);
        headers.set("Authorization", "Basic " + auth);
        MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
        body.add("grant_type", "refresh_token");
        body.add("refresh_token", refreshToken);
        HttpEntity<MultiValueMap<String, String>> entity = new HttpEntity<>(body, headers);
        ResponseEntity<String> response = restTemplate.exchange(
                "https://accounts.spotify.com/api/token",
                HttpMethod.POST, entity, String.class
        );
        JsonNode data = objectMapper.readTree(response.getBody());
        accessToken = data.path("access_token").asText();
        int expiresIn = data.path("expires_in").asInt();
        tokenExpiry = LocalDateTime.now().plusSeconds(expiresIn-60);
        System.out.println("Access token refreshed successfully.");
    }
}
