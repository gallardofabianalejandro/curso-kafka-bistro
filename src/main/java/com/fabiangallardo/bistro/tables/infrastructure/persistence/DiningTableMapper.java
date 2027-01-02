package com.fabiangallardo.bistro.tables.infrastructure.persistence;

import com.fabiangallardo.bistro.tables.domain.model.DiningTable;
import org.mapstruct.Mapper;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface DiningTableMapper {

    DiningTable toDomain(DiningTableEntity entity);
}
