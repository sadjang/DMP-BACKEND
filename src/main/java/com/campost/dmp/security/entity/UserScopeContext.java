package com.campost.dmp.security.entity;


import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class UserScopeContext {

    private Long userId;
    private Long clientId;
    private Long agenceId;
    private List<Long> agenceIdsRegion;
    private Long createdBy;
}