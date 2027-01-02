package com.fabiangallardo.bistro.reservations.infrastructure.persistence;

import com.fabiangallardo.bistro.reservations.domain.model.ReservationStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.UUID;
import org.hibernate.annotations.JdbcType;
import org.hibernate.type.descriptor.jdbc.LocalDateTimeJdbcType;
import org.jspecify.annotations.Nullable;

@Entity
@Table(schema = "reservations", name = "reservation")
class ReservationEntity {

    @Id
    private UUID id = new UUID(0, 0);

    @Column(name = "reservation_code", nullable = false, unique = true, length = 8)
    private String reservationCode = "";

    @Column(name = "customer_name", nullable = false, length = 100)
    private String customerName = "";

    @Column(name = "customer_email", nullable = false, length = 254)
    private String customerEmail = "";

    // Hora local del restaurante: se guarda tal cual, sin la conversión a UTC de hibernate.jdbc.time_zone.
    @JdbcType(LocalDateTimeJdbcType.class)
    @Column(name = "reservation_time", nullable = false)
    private LocalDateTime reservationTime = LocalDateTime.MIN;

    @Column(name = "party_size", nullable = false)
    private int partySize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ReservationStatus status = ReservationStatus.PENDING;

    @Column(name = "assigned_table_id")
    private @Nullable Long assignedTableId;

    protected ReservationEntity() {}

    @Default
    ReservationEntity(
            UUID id,
            String reservationCode,
            String customerName,
            String customerEmail,
            LocalDateTime reservationTime,
            int partySize,
            ReservationStatus status,
            @Nullable Long assignedTableId) {
        this.id = id;
        this.reservationCode = reservationCode;
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.reservationTime = reservationTime;
        this.partySize = partySize;
        this.status = status;
        this.assignedTableId = assignedTableId;
    }

    public UUID getId() {
        return id;
    }

    public String getReservationCode() {
        return reservationCode;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public LocalDateTime getReservationTime() {
        return reservationTime;
    }

    public int getPartySize() {
        return partySize;
    }

    public ReservationStatus getStatus() {
        return status;
    }

    public @Nullable Long getAssignedTableId() {
        return assignedTableId;
    }
}
