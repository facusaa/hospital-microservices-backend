package ar.edu.utn.bda.farmacia.dto;

/** Campos utilizados de cada elemento de results[] de OpenFDA Drug Enforcement. */
public record RecallFda(String recallNumber, String classification, String status,
                        String productDescription, String reasonForRecall,
                        String codeInfo, String reportDate) {
}
