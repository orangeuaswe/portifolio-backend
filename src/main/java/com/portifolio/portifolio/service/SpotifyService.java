package com.portifolio.portifolio.service;

import com.portifolio.portifolio.dto.NowPlayingResponse;
import com.portifolio.portifolio.dto.Track;
import com.portifolio.portifolio.dto.RecentTrack;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
    private Instant tokenExpiry;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private static final Logger log = LoggerFactory.getLogger(SpotifyService.class);
    private static final Duration RECENT_TTL = Duration.ofSeconds(60);
    private static final int RECENT_COUNT = 5;
    private List<RecentTrack> recentCache = new ArrayList<>();
    private Instant recentCachedAt = Instant.EPOCH;
    public SpotifyService()
    {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3000);
        factory.setReadTimeout(3000);
        this.restTemplate = new RestTemplate(factory);
    }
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
                return fetchLastPlayed();
            }
            JsonNode data = objectMapper.readTree(response.getBody());
            boolean isPlaying = data.path("is_playing").asBoolean(false);
            if(!isPlaying)
            {
                return fetchLastPlayed();
            }
            JsonNode item = data.path("item");
            if(!item.isObject())
            {
                return fetchLastPlayed();
            }
            String trackName = item.path("name").asText();
            List<String> artists = new ArrayList<>();
            JsonNode artistsNode = item.path("artists");
            for(JsonNode artist :  artistsNode)
            {
                artists.add(artist.path("name").asText());
            }

            JsonNode album = item.path("album");
            String albumName = album.path("name").asText();
            String albumArt = null;
            JsonNode images = album.path("images");
            if(images.isArray() && images.size() > 0)
            {
                albumArt = images.get(0).path("url").asText();
            }

            long duration = item.path("duration_ms").asLong();
            long progress = data.path("progress_ms").asLong();

            String externalUrl = null;
            JsonNode externalUrls = item.path("external_urls");
            if(!externalUrls.isMissingNode())
            {
                externalUrl = externalUrls.path("spotify").asText();
            }

            Track track = new Track(trackName, artists, albumName, albumArt, duration, externalUrl);
            return new NowPlayingResponse(true,"Spotify", track, progress, null);
        } catch (Exception e) {
            System.err.println("Error in SpotifyService " + e.getMessage());
            return NowPlayingResponse.empty();
        }
    }
    private void ensureValidAccessToken() throws Exception
    {
        if(accessToken == null || tokenExpiry == null || Instant.now().isAfter(tokenExpiry))
        {
            refreshAccessToken();
        }
    }
    public synchronized List<RecentTrack> getRecentlyPlayed()
    {
        if(Instant.now().isBefore(recentCachedAt.plus(RECENT_TTL)))
        {
            return recentCache;
        }
        try
        {
            recentCache = fetchRecent(20, RECENT_COUNT);
        }
        catch(HttpClientErrorException.Unauthorized e)
        {
            accessToken = null;
            log.warn("spotify rejected the access token, will refresh");
        }
        catch(Exception e)
        {
            log.warn("spotify recently played lookup failed", e);
        }
        recentCachedAt = Instant.now();
        return recentCache;
    }
    private NowPlayingResponse fetchLastPlayed() throws Exception
    {
        List<RecentTrack> last = fetchRecent(1,1);
        if(last.isEmpty())
        {
            return NowPlayingResponse.empty();
        }
        RecentTrack recent = last.get(0);
        return new NowPlayingResponse(false, "Spotify", recent.getTrack(),0,recent.getPlayedAt());
    }
    private List<RecentTrack> fetchRecent(int fetch, int keep) throws Exception
    {
        ResponseEntity<String> response = get("https://api.spotify.com/v1/me/player/recently-played?limit="+fetch);
        List<RecentTrack> output = new ArrayList<>();
        if(response.getBody() == null)
        {
            return output;
        }
        Set<String> seen = new HashSet<>();
        for(JsonNode play : objectMapper.readTree(response.getBody()).path("items"))
        {
            JsonNode track = play.path("track");
            if(!track.isObject() || !seen.add(track.path("id").asText()))
            {
                continue;
            }
            output.add(new RecentTrack(toTrack(track), play.path("played_at").asText(null)));
            if(output.size() == keep)
            {
                break;
            }
        }
        return output;
    }
    private Track toTrack(JsonNode item)
    {
        String trackName = item.path("name").asText();
        List<String> artists = new ArrayList<>();
        for(JsonNode artist : item.path("artists"))
        {
            artists.add(artist.path("name").asText());
        }
        JsonNode album = item.path("album");
        String albumName = album.path("name").asText();
        String albumArt = null;
        JsonNode images = album.path("images");
        if(images.isArray() && images.size()>0)
        {
            albumArt = images.get(0).path("url").asText();
        }
        long duration = item.path("duration_ms").asLong();
        String externalUrl = item.path("external_urls").path("spotify").asText(null);
        return new Track(trackName, artists,albumName,albumArt, duration, externalUrl);
    }
    private ResponseEntity<String> get(String url) throws Exception
    {
        ensureValidAccessToken();
        HttpHeaders head = new HttpHeaders();
        head.setBearerAuth(accessToken);
        return restTemplate.exchange(url, HttpMethod.GET, new HttpEntity<>(head), String.class);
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
        tokenExpiry = Instant.now().plusSeconds(expiresIn-60);
        log.info("Access token refreshed successfully.");
    }
}
