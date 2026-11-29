package com.cliniflow.triage.dto;

import com.cliniflow.triage.EtatConscience;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/** Signes rapportés ou mesurés. Les bornes écartent les valeurs physiologiquement impossibles. */
public record EvaluationTriageRequest(
        @NotNull @Min(0) @Max(120) Integer age,
        @NotNull @Min(20) @Max(250) Integer frequenceCardiaque,
        @NotNull @Min(50) @Max(100) Integer saturationOxygene,
        @NotNull @DecimalMin("30.0") @DecimalMax("44.0") Double temperature,
        @NotNull @Min(0) @Max(10) Integer douleur,
        @NotNull EtatConscience etatConscience) {
}
