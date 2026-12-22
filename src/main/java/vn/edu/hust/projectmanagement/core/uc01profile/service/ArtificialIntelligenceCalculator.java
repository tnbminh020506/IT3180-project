package vn.edu.hust.projectmanagement.core.uc01profile.service;

import org.springframework.stereotype.Component;

@Component
public class ArtificialIntelligenceCalculator extends WeightedCompetencyCalculator {

    @Override
    public String type() {
        return "ARTIFICIAL_INTELLIGENCE";
    }
}
