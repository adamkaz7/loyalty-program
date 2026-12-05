package com.adamkaz7.loyaltyprogram.mapper;

import com.adamkaz7.loyaltyprogram.dto.CampaignDTO;
import com.adamkaz7.loyaltyprogram.model.Campaign;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface CampaignMapper {
    @Mapping(target = "id", ignore = true)
    Campaign toEntity(CampaignDTO dto);
    CampaignDTO toDto(Campaign campaign);
}
