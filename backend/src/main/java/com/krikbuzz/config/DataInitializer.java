
package com.krikbuzz.config;

import com.krikbuzz.entity.Match;
import com.krikbuzz.repository.MatchRepository;

import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DataInitializer {

    @Bean
    CommandLineRunner initializeMatch(MatchRepository matchRepository) {
        return args -> {

            if (matchRepository.count() == 0) {

                Match match = new Match();

                match.setTeamA("India");
                match.setTeamB("Australia");
                match.setStatus("LIVE");
                match.setTotalRuns(0);
                match.setWickets(0);
                match.setLegalBalls(0);
                match.setInnings(1);

                matchRepository.save(match);

                System.out.println("Demo cricket match created!");
            }
        };
    }
}
