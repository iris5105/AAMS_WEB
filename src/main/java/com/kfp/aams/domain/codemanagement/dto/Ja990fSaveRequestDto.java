package com.kfp.aams.domain.codemanagement.dto;

import lombok.Data;

import java.util.List;

@Data
public class Ja990fSaveRequestDto {
    private List<Ja990fTrDto> transactions;
    private List<Ja990fJeokyoDto> descriptions;
    private List<Ja990fEntryDto> entries;
    private List<Ja990fMarketDto> markets;
}
