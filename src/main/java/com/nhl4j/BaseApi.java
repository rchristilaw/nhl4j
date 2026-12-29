package com.nhl4j;

import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import com.nhl4j.domain.*;
import com.nhl4j.exception.StatsApiException;
import com.nhl4j.serializers.espn.*;
import com.nhl4j.serializers.nhl.NhlGameDeserializer;
import com.nhl4j.serializers.nhl.NhlScheduleDeserializer;
import com.nhl4j.serializers.nhl.NhlTeamDeserializer;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.RequestEntity;
import org.springframework.web.client.RestTemplate;

import java.io.IOException;
import java.util.*;

public abstract class BaseApi {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public BaseApi(RestTemplate restTemplate, ApiSource apiSource) {
        this.restTemplate = restTemplate;
        this.objectMapper = configureObjectMapper(apiSource);
    }

    private ObjectMapper configureObjectMapper(ApiSource apiSource) {
        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        SimpleModule module = new SimpleModule();

        if (apiSource.isEspn()) {
            module.addDeserializer(Schedule.class, new EspnScheduleDeserializer());
            module.addDeserializer(Game.class, new EspnGameDeserializer(apiSource));
            module.addDeserializer(Team.class, new EspnTeamDeserializer());
            module.addDeserializer(Player[].class, new EspnRosterDeserializer());
            module.addDeserializer(Team[].class, new EspnTeamsListDeserializer(objectMapper));
        } else {
            module.addDeserializer(Game.class, new NhlGameDeserializer());
            module.addDeserializer(Schedule.class, new NhlScheduleDeserializer(objectMapper));
            module.addDeserializer(Team[].class, new NhlTeamDeserializer());
        }

        objectMapper.registerModule(module);
        return objectMapper;
    }

    public <T> T doGet(String url, Class<T> objectType) throws IOException {
        // Built without new HttpEntity<>(HttpHeaders): that constructor only exists in Spring 7, so using it
        // fails with NoSuchMethodError for consumers whose dependency management keeps them on Spring 6.2.
        HttpEntity<?> entity = RequestEntity.get(url)
                .header("Accept", MediaType.APPLICATION_JSON.getType())
                .build();

        HttpEntity<String> response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                String.class);

        return objectMapper.readValue(response.getBody(), objectType);
    }

    public abstract List<Team> getTeams() throws StatsApiException;;
    public abstract Team getTeam(String teamId) throws StatsApiException;
    public abstract Schedule getScheduleForDate(Date date) throws StatsApiException;
    public abstract Game getBoxscore(String gameId) throws StatsApiException;
}
