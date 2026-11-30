package com.verifyoffer.dto;

import lombok.*;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DnsCheckResult {
    private String extractedDomain;
    private boolean dnsValid;
    private boolean mxValid;
    private List<String> mxRecords;
    private List<String> ipAddresses;
    private boolean freeWebmail;
    private String lookalikeTarget;
    private Integer lookalikeDistance;
}
