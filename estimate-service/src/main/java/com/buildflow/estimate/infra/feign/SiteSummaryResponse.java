package com.buildflow.estimate.infra.feign;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** 견적서 엑셀 머리(현장명·수신처)에 쓸 현장 요약. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SiteSummaryResponse(boolean success, Site data) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Site(Long id, String siteName, Client client) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Client(Long id, String companyName) {
    }
}
