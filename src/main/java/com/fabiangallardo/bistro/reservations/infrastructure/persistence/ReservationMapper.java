package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)
interface ReservationMapper {

    ReservationEntity toEntity(Reservation reservation);

    /** {@code confirm} es una transición del dominio, no un dato que copiar. */
    @Mapping(target = "confirm", ignore = true)
    Reservation toDomain(ReservationEntity entity);
}
