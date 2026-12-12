package com.adamkaz7.loyaltyprogram.mapper;

import com.adamkaz7.loyaltyprogram.dto.PointsTransactionDTO;
import com.adamkaz7.loyaltyprogram.model.PointsTransaction;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface PointsTransactionMapper {
    PointsTransactionDTO toDto(PointsTransaction transaction);
}
