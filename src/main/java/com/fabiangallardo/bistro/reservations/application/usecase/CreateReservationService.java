package com.fabiangallardo.bistro.reservations.application.usecase;

import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeInPastException;
import com.fabiangallardo.bistro.reservations.domain.exception.ReservationTimeTooFarException;
import com.fabiangallardo.bistro.reservations.domain.model.Reservation;
import com.fabiangallardo.bistro.reservations.domain.model.TableCandidate;
import com.fabiangallardo.bistro.reservations.domain.port.in.CreateReservationUseCase;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationCodeGenerator;
import com.fabiangallardo.bistro.reservations.domain.port.out.ReservationRepository;
import com.fabiangallardo.bistro.reservations.domain.port.out.TableCatalog;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * No es transaccional: abre dos transacciones, una para dejar registrado el pedido y otra para
 * decidirlo. Si la segunda falla, la reserva queda pendiente.
 */
@Service
public class CreateReservationService implements CreateReservationUseCase {

    private final ReservationRepository reservations;
    private final TableCatalog tables;
    private final ReservationCodeGenerator codes;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public CreateReservationService(
            ReservationRepository reservations,
            TableCatalog tables,
            ReservationCodeGenerator codes,
            Clock reservationClock,
            PlatformTransactionManager transactionManager) {
        this.reservations = reservations;
        this.tables = tables;
        this.codes = codes;
        this.clock = reservationClock;
        this.transaction = new TransactionTemplate(transactionManager);
        // La consulta posterior al bloqueo tiene que ver lo que confirmó quien lo tenía antes.
        this.transaction.setIsolationLevel(TransactionDefinition.ISOLATION_READ_COMMITTED);
    }

    @Override
    public Reservation create(Command command) {
        checkTime(command.reservationTime());
        var pending = transaction.execute(status -> register(command));
        return transaction.execute(status -> decide(pending));
    }

    private void checkTime(LocalDateTime time) {
        var now = LocalDateTime.now(clock);
        if (!time.isAfter(now)) {
            throw new ReservationTimeInPastException();
        }
        if (time.isAfter(now.plusYears(1))) {
            throw new ReservationTimeTooFarException();
        }
    }

    private Reservation register(Command command) {
        var code = codes.next();
        while (reservations.existsByCode(code)) {
            code = codes.next();
        }
        var reservation = Reservation.pending(
                UUID.randomUUID(),
                code,
                command.customerName(),
                command.customerEmail(),
                command.reservationTime(),
                command.partySize());
        reservations.save(reservation);
        return reservation;
    }

    private Reservation decide(Reservation pending) {
        var decided = tables.findCandidates(pending.partySize()).stream()
                .filter(this::lockAndCheckFree)
                .findFirst()
                .map(table -> pending.confirm(table.id()))
                .orElseGet(pending::reject);
        reservations.save(decided);
        return decided;
    }

    /** El orden importa: primero se bloquea la mesa y recién entonces se mira si está libre. */
    private boolean lockAndCheckFree(TableCandidate table) {
        tables.lock(table.id());
        return !reservations.hasConfirmedReservation(table.id());
    }
}
