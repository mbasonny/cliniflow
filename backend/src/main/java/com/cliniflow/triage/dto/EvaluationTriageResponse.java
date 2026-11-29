package com.cliniflow.triage.dto;

import com.cliniflow.triage.Orientation;
import java.util.List;

public record EvaluationTriageResponse(
        int niveau,
        String libelle,
        int delaiMaximalMinutes,
        Orientation orientation,
        String strategie,
        List<String> raisons) {
}
